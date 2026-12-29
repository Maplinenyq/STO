package com.sto.module.knowledge.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.sto.module.knowledge.document.EsChunkDoc;
import com.sto.module.knowledge.dto.RetrievedChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 向量召回：直接查 ES 的 dense_vector(HNSW) 索引，按课程过滤后取最近邻。
 * 不再把切片加载进应用内存，也不做全量余弦扫描。
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "sto.vector", name = "engine", havingValue = "es", matchIfMissing = true)
public class EsVectorSearchService implements VectorSearch {

    private final ElasticsearchClient elasticsearchClient;
    private final EmbeddingService embeddingService;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String indexName;

    @Value("${sto.vector.top-k:10}")
    private int topK;

    /** 原始余弦相似度阈值；ES 的 cosine 打分是 (1 + cosine) / 2，查询时换算成 _score 阈值。 */
    @Value("${sto.vector.similarity-threshold:0.5}")
    private double similarityThreshold;

    @Value("${sto.vector.num-candidates:100}")
    private int numCandidates;

    @Override
    public List<RetrievedChunk> search(Long courseId, String question) {
        List<Float> queryVector = toList(embeddingService.embed(question));
        double scoreThreshold = (1 + similarityThreshold) / 2;
        try {
            SearchResponse<EsChunkDoc> response = elasticsearchClient.search(search -> search
                            .index(indexName)
                            .knn(knn -> knn
                                    .field("embedding")
                                    .queryVector(queryVector)
                                    .k(topK)
                                    .numCandidates(Math.max(numCandidates, topK * 10))
                                    .filter(filter -> filter.term(term -> term
                                            .field("courseId")
                                            .value(courseId))))
                            .size(topK),
                    EsChunkDoc.class);

            List<RetrievedChunk> hits = new ArrayList<>();
            for (Hit<EsChunkDoc> hit : response.hits().hits()) {
                EsChunkDoc document = hit.source();
                if (document == null) {
                    continue;
                }
                double score = hit.score() == null ? 0 : hit.score();
                if (score < scoreThreshold) {
                    continue;
                }
                hits.add(new RetrievedChunk(document.getChunkId(), document.getContent(),
                        document.getPageNo() == null ? 0 : document.getPageNo(),
                        document.getChapter(), document.getCoursewareId(), score));
            }
            return hits;
        } catch (Exception e) {
            log.warn("ES 向量召回失败: {}", e.getMessage());
            return List.of();
        }
    }

    private List<Float> toList(float[] vector) {
        List<Float> values = new ArrayList<>(vector.length);
        for (float value : vector) {
            values.add(value);
        }
        return values;
    }
}
