package com.sto.module.knowledge.service;

import com.sto.module.knowledge.document.ChunkDocument;
import com.sto.module.knowledge.dto.RetrievedChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 旧版向量召回：按课程加载切片向量并缓存，查询时在应用层计算余弦相似度。
 * 默认不启用，仅在 sto.vector.engine=mongo 时作为回滚方案生效。
 * 注意 $vectorSearch 是 MongoDB Atlas 专属能力，社区版 mongo:7.0 无法使用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "sto.vector", name = "engine", havingValue = "mongo")
public class VectorSearchService implements VectorSearch {

    private final MongoTemplate mongoTemplate;
    private final EmbeddingService embeddingService;

    private final Map<Long, List<VectorEntry>> cache = new ConcurrentHashMap<>();

    @Value("${sto.vector.top-k:10}")
    private int topK;

    @Value("${sto.vector.similarity-threshold:0.5}")
    private double similarityThreshold;

    @Override
    public List<RetrievedChunk> search(Long courseId, String question) {
        List<VectorEntry> entries = load(courseId);
        if (entries.isEmpty()) {
            return List.of();
        }
        float[] queryVector = embeddingService.embed(question);
        double queryNorm = norm(queryVector);

        return entries.stream()
                .map(entry -> new ScoredChunk(entry.document(),
                        cosine(queryVector, queryNorm, entry.vector(), entry.norm())))
                .filter(scored -> scored.score() >= similarityThreshold)
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(topK)
                .map(scored -> {
                    ChunkDocument document = scored.document();
                    return new RetrievedChunk(document.getChunkId(), document.getContent(),
                            document.getPageNo(), document.getChapter(),
                            document.getCoursewareId(), scored.score());
                })
                .toList();
    }

    @Override
    public void invalidate(Long courseId) {
        cache.remove(courseId);
    }

    private List<VectorEntry> load(Long courseId) {
        return cache.computeIfAbsent(courseId, id -> {
            List<ChunkDocument> documents = mongoTemplate.find(
                    Query.query(Criteria.where("courseId").is(id)), ChunkDocument.class);
            List<VectorEntry> entries = new ArrayList<>(documents.size());
            for (ChunkDocument document : documents) {
                if (document.getEmbedding() == null || document.getEmbedding().isEmpty()) {
                    continue;
                }
                float[] vector = toArray(document.getEmbedding());
                entries.add(new VectorEntry(document, vector, norm(vector)));
            }
            log.info("课程 {} 加载向量切片 {} 条", id, entries.size());
            return List.copyOf(entries);
        });
    }

    private float[] toArray(List<Float> values) {
        float[] array = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            array[i] = values.get(i);
        }
        return array;
    }

    private double norm(float[] vector) {
        double sum = 0;
        for (float value : vector) {
            sum += (double) value * value;
        }
        return Math.sqrt(sum);
    }

    private double cosine(float[] a, double normA, float[] b, double normB) {
        if (normA == 0 || normB == 0 || a.length != b.length) {
            return 0;
        }
        double dot = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
        }
        return dot / (normA * normB);
    }

    private record VectorEntry(ChunkDocument document, float[] vector, double norm) {
    }

    private record ScoredChunk(ChunkDocument document, double score) {
    }
}
