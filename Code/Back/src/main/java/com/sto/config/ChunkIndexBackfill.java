package com.sto.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.sto.module.knowledge.document.ChunkDocument;
import com.sto.module.knowledge.service.ChunkIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 切片索引回填：ES 索引被删除/重建（例如 dense_vector mapping 变更）后，
 * 以 MongoDB 中的切片归档为源把向量与正文重新灌回 ES，无需重新解析课件。
 *
 * 仅在索引中没有任何带向量的文档时执行，正常启动不会覆盖已有数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "sto.vector", name = "engine", havingValue = "es", matchIfMissing = true)
public class ChunkIndexBackfill implements ApplicationRunner {

    private static final int BATCH_SIZE = 200;

    private final MongoTemplate mongoTemplate;
    private final ChunkIndexService chunkIndexService;
    private final ElasticsearchIndexInitializer indexInitializer;
    private final ElasticsearchClient elasticsearchClient;

    @Value("${sto.retrieval.index:courseware_chunk}")
    private String chunkIndexName;

    @Value("${sto.chunk-index.backfill:true}")
    private boolean enabled;

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                Thread.sleep(5000);
                indexInitializer.ensureIndices();
                if (vectorChunkCount() > 0) {
                    log.info("切片索引 {} 已存在向量文档，跳过回填", chunkIndexName);
                    return;
                }
                List<ChunkDocument> archived = mongoTemplate.findAll(ChunkDocument.class);
                if (archived.isEmpty()) {
                    log.info("MongoDB 无切片归档，跳过回填");
                    return;
                }
                for (int from = 0; from < archived.size(); from += BATCH_SIZE) {
                    List<ChunkDocument> batch = new ArrayList<>(
                            archived.subList(from, Math.min(from + BATCH_SIZE, archived.size())));
                    chunkIndexService.bulkIndex(batch);
                }
                log.info("切片索引回填完成，共 {} 条", archived.size());
            } catch (Exception e) {
                log.warn("切片索引回填失败: {}", e.getMessage());
            }
        });
    }

    /** 只统计带向量的文档：索引非空但全是旧文档（无 embedding）时仍需回填。 */
    private long vectorChunkCount() throws Exception {
        return elasticsearchClient.count(count -> count
                .index(chunkIndexName)
                .query(query -> query.exists(exists -> exists.field("embedding")))).count();
    }
}
