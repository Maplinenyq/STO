package com.sto.module.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.chat.document.ChatMessageDoc;
import com.sto.module.chat.dto.ChatRequest;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.knowledge.dto.RetrievedChunk;
import com.sto.module.knowledge.service.RetrievalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class ChatService {

    private static final long SSE_TIMEOUT = 300_000L;
    private static final int HISTORY_LIMIT = 10;

    private final ChatClient chatClient;
    private final RetrievalService retrievalService;
    private final ChatHistoryService historyService;
    private final CourseMapper courseMapper;
    private final ObjectMapper objectMapper;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       RetrievalService retrievalService,
                       ChatHistoryService historyService,
                       CourseMapper courseMapper,
                       ObjectMapper objectMapper) {
        this.chatClient = chatClientBuilder.build();
        this.retrievalService = retrievalService;
        this.historyService = historyService;
        this.courseMapper = courseMapper;
        this.objectMapper = objectMapper;
    }

    public void stream(ChatRequest request, Long userId, SseEmitter emitter) {
        try {
            List<Message> history = historyService.recent(request.conversationId(), HISTORY_LIMIT);
            List<RetrievedChunk> chunks = retrievalService.retrieve(request.courseId(), request.question());
            Course course = courseMapper.selectById(request.courseId());
            String courseName = course == null ? "当前课程" : course.getName();

            historyService.save(request.conversationId(), request.courseId(), userId, "user", request.question());
            send(emitter, "meta", Map.of("references", toReferences(chunks)));

            String systemPrompt = buildSystemPrompt(courseName, chunks);
            StringBuilder answer = new StringBuilder();
            AtomicBoolean closed = new AtomicBoolean(false);

            Flux<String> flux = chatClient.prompt()
                    .system(systemPrompt)
                    .messages(history)
                    .user(request.question())
                    .stream()
                    .content();

            Disposable subscription = flux.subscribe(
                    token -> {
                        answer.append(token);
                        sendQuietly(emitter, "delta", Map.of("content", token), closed);
                    },
                    error -> {
                        log.error("流式回答失败", error);
                        sendQuietly(emitter, "error",
                                Map.of("message", "回答生成失败，请稍后重试"), closed);
                        saveAssistant(request, userId, answer.toString());
                        emitter.complete();
                    },
                    () -> {
                        saveAssistant(request, userId, answer.toString());
                        sendQuietly(emitter, "done",
                                Map.of("conversationId", request.conversationId()), closed);
                        emitter.complete();
                    });

            emitter.onCompletion(subscription::dispose);
            emitter.onTimeout(() -> {
                subscription.dispose();
                emitter.complete();
            });
        } catch (Exception e) {
            log.error("问答链路异常", e);
            try {
                send(emitter, "error", Map.of("message", "问答服务暂时不可用，请稍后重试"));
            } catch (Exception ignored) {
                // 客户端可能已断开
            }
            emitter.completeWithError(e);
        }
    }

    private void saveAssistant(ChatRequest request, Long userId, String answer) {
        if (answer != null && !answer.isBlank()) {
            historyService.save(request.conversationId(), request.courseId(), userId,
                    "assistant", answer);
        }
    }

    private List<Map<String, Object>> toReferences(List<RetrievedChunk> chunks) {
        return chunks.stream()
                .map(chunk -> {
                    Map<String, Object> reference = new LinkedHashMap<>();
                    reference.put("pageNo", chunk.pageNo());
                    reference.put("chapter", chunk.chapter());
                    reference.put("snippet", snippet(chunk.content()));
                    return reference;
                })
                .toList();
    }

    private String snippet(String content) {
        if (content == null) {
            return "";
        }
        String singleLine = content.replaceAll("\\s+", " ").trim();
        return singleLine.length() <= 80 ? singleLine : singleLine.substring(0, 80) + "...";
    }

    private String buildSystemPrompt(String courseName, List<RetrievedChunk> chunks) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是《").append(courseName).append("》课程的 AI 助教，面向学生答疑。\n\n");
        prompt.append("【角色与边界】\n")
                .append("只依据下方提供的课件片段作答，不编造课件之外的课程内容；")
                .append("不要直接给出完整答案或最终结论，先用问题引导学生思考。\n\n");
        prompt.append("【知识片段】\n");
        if (chunks.isEmpty()) {
            prompt.append("本次未检索到相关课件片段。请明确告知学生该问题超出本课范围，")
                    .append("不要用通用知识冒充课程内容。\n\n");
        } else {
            for (RetrievedChunk chunk : chunks) {
                prompt.append("[第").append(chunk.pageNo()).append("页");
                if (chunk.chapter() != null && !chunk.chapter().isBlank()) {
                    prompt.append(" · ").append(chunk.chapter());
                }
                prompt.append("]\n").append(chunk.content()).append("\n\n");
            }
        }
        prompt.append("【输出约束】\n")
                .append("先用一句话复述学生的问题，再追问一次以确认理解；必要时给出分层提示。")
                .append("学生连续追问或明确表示无法作答时，才给出要点归纳。")
                .append("回答使用中文，引用课件内容时标注页码。\n");
        return prompt.toString();
    }

    private void send(SseEmitter emitter, String event, Object data) throws IOException {
        emitter.send(SseEmitter.event()
                .name(event)
                .data(objectMapper.writeValueAsString(data), MediaType.APPLICATION_JSON));
    }

    private void sendQuietly(SseEmitter emitter, String event, Object data, AtomicBoolean closed) {
        if (closed.get()) {
            return;
        }
        try {
            send(emitter, event, data);
        } catch (Exception e) {
            closed.set(true);
            log.debug("SSE 连接已断开: {}", e.getMessage());
            emitter.complete();
        }
    }
}
