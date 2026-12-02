package com.sto.config;

import com.sto.module.chat.document.ChatMessageDoc;
import com.sto.module.knowledge.document.ChunkDocument;
import com.sto.module.knowledge.document.CoursewareTextDoc;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/**
 * Mongo 索引改为启动后按需创建：Mongo 未就绪时只告警，不阻断登录等不依赖 Mongo 的接口。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MongoIndexInitializer implements ApplicationRunner {

    private final MongoTemplate mongoTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            mongoTemplate.indexOps(ChunkDocument.class)
                    .ensureIndex(new Index().on("chunkId", Sort.Direction.ASC).unique());
            mongoTemplate.indexOps(ChunkDocument.class)
                    .ensureIndex(new Index().on("courseId", Sort.Direction.ASC));
            mongoTemplate.indexOps(CoursewareTextDoc.class)
                    .ensureIndex(new Index().on("coursewareId", Sort.Direction.ASC));
            mongoTemplate.indexOps(ChatMessageDoc.class)
                    .ensureIndex(new Index().on("conversationId", Sort.Direction.ASC));
            mongoTemplate.indexOps(ChatMessageDoc.class)
                    .ensureIndex(new Index().on("conversationId", Sort.Direction.ASC)
                            .on("createdAt", Sort.Direction.ASC));
            log.info("MongoDB 索引检查完成");
        } catch (Exception e) {
            log.warn("MongoDB 索引初始化失败，Mongo 相关功能暂不可用: {}", e.getMessage());
        }
    }
}
