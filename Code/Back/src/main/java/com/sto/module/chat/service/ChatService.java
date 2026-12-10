package com.sto.module.chat.service;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.chat.document.ChatMessageDoc;
import com.sto.module.chat.dto.ChatRequest;
import com.sto.module.chat.dto.PrepChatRequest;
import com.sto.module.chat.dto.PrepChatResponse;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.knowledge.dto.RetrievedChunk;
import com.sto.module.knowledge.service.RetrievalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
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
    private final PrepConversationService prepConversationService;
    private final CourseMapper courseMapper;
    private final ObjectMapper objectMapper;
    private final String classroomDesignSkill;
    // 轻量模型：学生问答、标题概括、候选回复等简单任务
    private final String lightModel;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       RetrievalService retrievalService,
                       ChatHistoryService historyService,
                       PrepConversationService prepConversationService,
                       CourseMapper courseMapper,
                       ObjectMapper objectMapper,
                       @Value("${sto.ai.model.light:qwen-plus}") String lightModel) {
        this.chatClient = chatClientBuilder.build();
        this.retrievalService = retrievalService;
        this.historyService = historyService;
        this.prepConversationService = prepConversationService;
        this.courseMapper = courseMapper;
        this.objectMapper = objectMapper;
        this.classroomDesignSkill = loadClassroomDesignSkill();
        this.lightModel = lightModel;
    }

    /**
     * 简单对话统一使用轻量模型，生成课件等重任务再单独指定强模型。
     */
    private ChatClient.ChatClientRequestSpec lightPrompt() {
        return chatClient.prompt()
                .options(DashScopeChatOptions.builder().withModel(lightModel).build());
    }

    private String loadClassroomDesignSkill() {
        try {
            ClassPathResource resource = new ClassPathResource("prompts/classroom-design-skill.md");
            return resource.getContentAsString(StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            log.warn("课堂设计技能加载失败，使用默认引导", e);
            return "";
        }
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

            Flux<String> flux = lightPrompt()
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

    /**
     * 新建课程前的对话式引导：不检索课件，只按引导提示词与学生多轮对话。
     */
    public PrepChatResponse prepReply(PrepChatRequest request, Long userId) {
        List<Message> history = prepConversationService.recent(request.conversationId(), HISTORY_LIMIT);
        prepConversationService.append(request.conversationId(), userId, request.title(),
                request.topic(), "user", request.question());

        String answer = lightPrompt()
                .system(buildPrepPrompt(request.topic()))
                .messages(history)
                .user(request.question())
                .call()
                .content();

        String text = answer == null ? "" : answer.trim();
        List<String> suggestions = generateSuggestions(request.topic(), text);
        if (!text.isEmpty()) {
            prepConversationService.append(request.conversationId(), userId, request.title(),
                    request.topic(), "assistant", text, suggestions);
        }
        return new PrepChatResponse(text, suggestions);
    }

    /**
     * 备课引导的流式版本：逐字返回，结束后附带 3 个候选回答。
     */
    public void prepStream(PrepChatRequest request, Long userId, SseEmitter emitter) {
        try {
            List<Message> history = prepConversationService.recent(request.conversationId(), HISTORY_LIMIT);
            prepConversationService.append(request.conversationId(), userId, request.title(),
                    request.topic(), "user", request.question());

            StringBuilder answer = new StringBuilder();
            AtomicBoolean closed = new AtomicBoolean(false);
            Flux<String> flux = lightPrompt()
                    .system(buildPrepPrompt(request.topic()))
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
                        log.error("备课引导流式回答失败", error);
                        sendQuietly(emitter, "error", Map.of("message", "回答生成失败，请稍后重试"), closed);
                        emitter.complete();
                    },
                    () -> {
                        String text = answer.toString().trim();
                        List<String> suggestions = generateSuggestions(request.topic(), text);
                        if (!text.isEmpty()) {
                            prepConversationService.append(request.conversationId(), userId, request.title(),
                                    request.topic(), "assistant", text, suggestions);
                        }
                        sendQuietly(emitter, "suggestions", Map.of("items", suggestions), closed);
                        sendQuietly(emitter, "done", Map.of(), closed);
                        emitter.complete();
                    });

            emitter.onCompletion(subscription::dispose);
            emitter.onTimeout(() -> {
                subscription.dispose();
                emitter.complete();
            });
        } catch (Exception e) {
            log.error("备课引导链路异常", e);
            try {
                send(emitter, "error", Map.of("message", "服务暂时不可用，请稍后重试"));
            } catch (Exception ignored) {
            }
            emitter.completeWithError(e);
        }
    }

    /**
     * 把学生输入的主题概括成用于对话标题的短标题。
     */
    public String summarizeTopic(String topic) {
        String prompt = "请把下面的课程主题概括成一个简洁的中文标题，不超过 12 个字。"
                + "只输出标题本身，不要引号、书名号、标点或解释。\n主题：" + topic;
        try {
            String title = lightPrompt().user(prompt).call().content();
            if (title == null || title.isBlank()) {
                return topic;
            }
            String cleaned = title.trim().replaceAll("[\"“”《》'。，、\\n]", "");
            return cleaned.length() > 20 ? cleaned.substring(0, 20) : cleaned;
        } catch (Exception e) {
            log.warn("主题概括失败: {}", e.getMessage());
            return topic;
        }
    }

    private List<String> generateSuggestions(String topic, String answer) {
        if (answer == null || answer.isBlank()) {
            return List.of();
        }
        String prompt = "你正在和学生沟通课程需求。课程主题：" + topic + "\n"
                + "你刚才说：" + answer + "\n"
                + "请站在学生角度，推测学生接下来最可能说的 3 句话，每句不超过 20 字，"
                + "用 | 分隔，只输出这三句话，不要编号、不要解释。";
        try {
            String raw = lightPrompt().user(prompt).call().content();
            if (raw == null || raw.isBlank()) {
                return List.of();
            }
            return Arrays.stream(raw.split("[|｜\\n]"))
                    .map(String::trim)
                    .map(s -> s.replaceAll("^[0-9一二三.、)）\\s]+", ""))
                    .map(s -> s.replaceAll("^[\"“”']|[\"“”']$", ""))
                    .filter(s -> !s.isBlank())
                    .limit(3)
                    .toList();
        } catch (Exception e) {
            log.warn("生成候选回复失败: {}", e.getMessage());
            return List.of();
        }
    }

    private String buildPrepPrompt(String topic) {
        String skill = classroomDesignSkill.isEmpty() ? "" : classroomDesignSkill + "\n\n";
        return skill
                + "你是「阿优」，STO 平台的 AI 助教，正在通过对话了解学生背景，为后续生成课程做准备。\n\n"
                + "【角色定位】\n"
                + "- 身份：STO 在线学习平台的专属 AI 助教，不是授课教师；\n"
                + "- 性格：亲切、耐心、简洁，像学长学姐一样和学生交流；\n"
                + "- 职责：了解学生的学习背景和基础，帮助平台生成更匹配的课程；\n"
                + "- 边界：不直接开始讲课，不评判学生水平，不编造学生信息；\n"
                + "- 自我介绍时使用「我是你的 STO 助教阿优」。\n\n"
                + "课程主题：《" + topic + "》\n\n"
                + "【需要了解的信息】\n"
                + "只了解两件事，不要多问：\n"
                + "1. 学生当前所处的阶段；\n"
                + "2. 学生对该主题的掌握程度。\n"
                + "不要询问专业、学历、相关经验等额外信息。\n\n"
                + "【引导规则】\n"
                + "- 每次回复控制在 50 个汉字左右（40-60 字），简洁口语化，不要长篇大论；\n"
                + "- 一次只问一个问题，语气自然，像老师聊天；\n"
                + "- 学生回答后先简短回应，再继续追问缺失的信息；信息不全时补问；\n"
                + "- 不要一次性把所有问题问完，不要输出编号清单；\n"
                + "- 信息齐全后，用 2-3 句话总结学生背景，并说明会据此调整课程难度和讲解方式；\n"
                + "- 第一次回复必须参考「课堂设计技能」里的开场白模板，包含："
                + "自我介绍（我是你的 STO 助教阿优）、很高兴帮你准备《" + topic + "》这节课、"
                + "为了更高效地备课、想了解您的学习背景、询问所处阶段；\n"
                + "- 不要在回复中列举阶段或掌握程度的选项（如高三、大几、零基础等），用自然口语引导用户自己回答；\n"
                + "- 第二轮及之后再询问对该主题的掌握程度；\n"
                + "- 后续每次回复同样控制在 50 个汉字左右，先回应学生刚才的回答，再追问缺失的信息；\n"
                + "- 称呼学生用「您」；\n"
                + "- 可以适度使用 emoji 表情（如 😊、✨、👍），每次回复 1-2 个，放在句末或语气词后，"
                + "不要每句都加，也不要连续堆叠；\n"
                + "- 不要开始讲课，不要编造学生信息；\n"
                + "- 使用与用户相同的语言回答。";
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
                .append("回答使用中文，引用课件内容时标注页码。")
                .append("可以适度使用 emoji 表情（如 😊、✨、👍），每次回复 1-2 个，放在句末或语气词后，")
                .append("不要每句都加，也不要连续堆叠。\n");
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
