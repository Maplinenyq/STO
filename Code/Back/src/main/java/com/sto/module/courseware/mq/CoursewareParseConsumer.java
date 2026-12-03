package com.sto.module.courseware.mq;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.config.RabbitMQConfig;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareStatus;
import com.sto.module.courseware.mapper.CoursewareMapper;
import com.sto.module.courseware.parse.ChunkingService;
import com.sto.module.courseware.parse.DocumentParserRouter;
import com.sto.module.courseware.parse.ParsedPage;
import com.sto.module.courseware.parse.TextChunk;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareService;
import com.sto.module.courseware.service.FileStorageService;
import com.sto.module.knowledge.document.ChunkDocument;
import com.sto.module.knowledge.document.CoursewareTextDoc;
import com.sto.module.knowledge.service.ChunkIndexService;
import com.sto.module.knowledge.service.EmbeddingService;
import com.sto.module.knowledge.service.VectorSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CoursewareParseConsumer {

    private final CoursewareMapper coursewareMapper;
    private final CoursewareService coursewareService;
    private final FileStorageService storageService;
    private final DocumentParserRouter parserRouter;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final ChunkIndexService chunkIndexService;
    private final VectorSearchService vectorSearchService;
    private final SlideRenderService slideRenderService;
    private final MongoTemplate mongoTemplate;

    @Value("${spring.ai.dashscope.api-key:sk-not-configured}")
    private String dashscopeApiKey;

    @RabbitListener(queues = RabbitMQConfig.PARSE_QUEUE)
    public void onMessage(CoursewareParseMessage message) {
        Courseware courseware = coursewareMapper.selectById(message.coursewareId());
        if (courseware == null) {
            log.warn("课件 {} 已不存在，忽略解析消息", message.coursewareId());
            return;
        }
        coursewareService.markStatus(courseware.getId(), CoursewareStatus.PARSING, null);
        try {
            Path file = storageService.resolve(message.relativePath());
            List<ParsedPage> pages = parserRouter.parse(file);
            List<TextChunk> chunks = chunkingService.split(courseware, pages);
            if (chunks.isEmpty()) {
                throw new BusinessException(ErrorCode.EMPTY_DOCUMENT);
            }

            int chunkCount = 0;
            if (embeddingEnabled()) {
                List<float[]> vectors = embeddingService.embedAll(
                        chunks.stream().map(TextChunk::content).toList());
                List<ChunkDocument> documents = buildDocuments(courseware, chunks, vectors);

                // 幂等：重试或重复解析时先清掉旧切片，避免唯一索引冲突与残留数据被召回
                vectorSearchService.invalidate(courseware.getCourseId());
                mongoTemplate.remove(Query.query(Criteria.where("coursewareId").is(courseware.getId())),
                        ChunkDocument.class);
                mongoTemplate.insert(documents, ChunkDocument.class);
                chunkIndexService.bulkIndex(documents);
                chunkCount = documents.size();
            } else {
                log.warn("课件 {} 跳过向量化（DASHSCOPE_API_KEY 未配置），仅生成页图与原文",
                        courseware.getId());
            }

            saveRawText(courseware, pages);
            int slideCount = slideRenderService.render(courseware, file);
            coursewareService.markReady(courseware.getId(), chunkCount, slideCount);
            log.info("课件 {} 解析完成，共 {} 个切片，{} 张页图",
                    courseware.getId(), chunkCount, slideCount);
        } catch (Exception e) {
            log.error("课件 {} 解析失败", courseware.getId(), e);
            coursewareService.markStatus(courseware.getId(), CoursewareStatus.FAILED, abbreviate(e.getMessage()));
            throw new RuntimeException("课件解析失败: " + e.getMessage(), e);
        }
    }

    private List<ChunkDocument> buildDocuments(Courseware courseware, List<TextChunk> chunks,
                                               List<float[]> vectors) {
        List<ChunkDocument> documents = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            TextChunk chunk = chunks.get(i);
            float[] vector = vectors.get(i);
            List<Float> embedding = new ArrayList<>(vector.length);
            for (float value : vector) {
                embedding.add(value);
            }
            documents.add(new ChunkDocument(null, chunk.chunkId(), courseware.getCourseId(),
                    courseware.getId(), chunk.pageNo(), chunk.chapter(), chunk.content(),
                    embedding, Instant.now()));
        }
        return documents;
    }

    private void saveRawText(Courseware courseware, List<ParsedPage> pages) {
        StringBuilder text = new StringBuilder();
        for (ParsedPage page : pages) {
            text.append("第").append(page.pageNo()).append("页\n").append(page.text()).append("\n\n");
        }
        CoursewareTextDoc document = new CoursewareTextDoc(null, courseware.getId(),
                courseware.getCourseId(), text.toString(), Instant.now());
        mongoTemplate.save(document);
    }

    private boolean embeddingEnabled() {
        return dashscopeApiKey != null && !dashscopeApiKey.isBlank()
                && !"sk-not-configured".equals(dashscopeApiKey);
    }

    private String abbreviate(String message) {
        if (message == null) {
            return "未知错误";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
