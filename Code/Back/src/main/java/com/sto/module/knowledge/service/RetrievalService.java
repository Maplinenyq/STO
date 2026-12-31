package com.sto.module.knowledge.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.sto.module.knowledge.document.EsChunkDoc;
import com.sto.module.knowledge.dto.RetrievedChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 混合召回：向量召回（默认 ES dense_vector kNN，engine=mongo 时回退应用层余弦扫描）
 * + ES 关键词召回，用 RRF 融合。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetrievalService {

    private static final int RRF_K = 60;

    private final VectorSearch vectorSearchService;
    private final ElasticsearchClient elasticsearchClient;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String indexName;

    @Value("${sto.retrieval.top-k:10}")
    private int recallTopK;

    @Value("${sto.retrieval.fusion-k:5}")
    private int fusionTopK;

    public List<RetrievedChunk> retrieve(Long courseId, String question) {
        List<RetrievedChunk> vectorHits = safeVectorSearch(courseId, question);
        List<RetrievedChunk> keywordHits = safeKeywordSearch(courseId, question);
        if (vectorHits.isEmpty() && keywordHits.isEmpty()) {
            return List.of();
        }
        return fuse(vectorHits, keywordHits);
    }

    private List<RetrievedChunk> safeVectorSearch(Long courseId, String question) {
        try {
            return vectorSearchService.search(courseId, question);
        } catch (Exception e) {
            log.warn("向量召回失败: {}", e.getMessage());
            return List.of();
        }
    }

    private List<RetrievedChunk> safeKeywordSearch(Long courseId, String question) {
        try {
            return keywordSearch(courseId, question);
        } catch (Exception e) {
            log.warn("关键词召回失败: {}", e.getMessage());
            return List.of();
        }
    }

    private List<RetrievedChunk> keywordSearch(Long courseId, String question) throws Exception {
        SearchResponse<EsChunkDoc> response = elasticsearchClient.search(search -> search
                        .index(indexName)
                        .query(query -> query.bool(bool -> bool
                                .must(must -> must.match(match -> match
                                        .field("content")
                                        .query(question)))
                                .filter(filter -> filter.term(term -> term
                                        .field("courseId")
                                        .value(courseId)))))
                        .size(recallTopK),
                EsChunkDoc.class);

        List<RetrievedChunk> hits = new ArrayList<>();
        for (Hit<EsChunkDoc> hit : response.hits().hits()) {
            EsChunkDoc document = hit.source();
            if (document == null) {
                continue;
            }
            hits.add(new RetrievedChunk(document.getChunkId(), document.getContent(),
                    document.getPageNo(), document.getChapter(), document.getCoursewareId(),
                    hit.score() == null ? 0 : hit.score()));
        }
        return hits;
    }

    private List<RetrievedChunk> fuse(List<RetrievedChunk> vectorHits, List<RetrievedChunk> keywordHits) {
        Map<String, Double> scores = new LinkedHashMap<>();
        Map<String, RetrievedChunk> chunks = new LinkedHashMap<>();
        accumulate(vectorHits, scores, chunks);
        accumulate(keywordHits, scores, chunks);

        return scores.entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<String, Double> entry) -> entry.getValue())
                        .reversed())
                .limit(fusionTopK)
                .map(entry -> {
                    RetrievedChunk chunk = chunks.get(entry.getKey());
                    return new RetrievedChunk(chunk.chunkId(), chunk.content(), chunk.pageNo(),
                            chunk.chapter(), chunk.coursewareId(), entry.getValue());
                })
                .toList();
    }

    private void accumulate(List<RetrievedChunk> hits, Map<String, Double> scores,
                            Map<String, RetrievedChunk> chunks) {
        for (int rank = 0; rank < hits.size(); rank++) {
            RetrievedChunk chunk = hits.get(rank);
            chunks.putIfAbsent(chunk.chunkId(), chunk);
            scores.merge(chunk.chunkId(), 1.0 / (RRF_K + rank + 1), Double::sum);
        }
    }
}
