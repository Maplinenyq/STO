package com.sto.module.chat.service;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.common.i18n.AppLocale;
import com.sto.module.chat.document.ChatMessageDoc;
import com.sto.module.chat.dto.ChatRequest;
import com.sto.module.chat.dto.HelpChatResponse;
import com.sto.module.chat.dto.PrepChatRequest;
import com.sto.module.chat.dto.PrepChatResponse;
import com.sto.module.chat.dto.ThinkingStep;
import com.sto.module.chat.tool.ClassroomTeachingTools;
import com.sto.module.chat.tool.ClassroomToolSession;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    private final ClassroomTeachingTools classroomTeachingTools;
    private final String classroomDesignSkill;
    private final String prepGuideSkill;
    private final String coursewareGuideSkill;
    private final String searchGuideSkill;
    private final String helpSkill;
    private final String qaSystemSkill;
    // 轻量模型：学生问答、标题概括、候选回复等简单任务
    private final String lightModel;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       RetrievalService retrievalService,
                       ChatHistoryService historyService,
                       PrepConversationService prepConversationService,
                       CourseMapper courseMapper,
                       ObjectMapper objectMapper,
                       ClassroomTeachingTools classroomTeachingTools,
                       @Value("${sto.ai.model.light:qwen-plus}") String lightModel) {
        this.chatClient = chatClientBuilder.build();
        this.retrievalService = retrievalService;
        this.historyService = historyService;
        this.prepConversationService = prepConversationService;
        this.courseMapper = courseMapper;
        this.objectMapper = objectMapper;
        this.classroomTeachingTools = classroomTeachingTools;
        this.classroomDesignSkill = loadPrompt("prompts/classroom-design-skill.md");
        this.prepGuideSkill = loadPrompt("prompts/prep-guide-skill.md");
        this.coursewareGuideSkill = loadPrompt("prompts/courseware-guide-skill.md");
        this.searchGuideSkill = loadPrompt("prompts/search-guide-skill.md");
        this.helpSkill = loadPrompt("prompts/help-skill.md");
        this.qaSystemSkill = loadPrompt("prompts/qa-system-skill.md");
        this.lightModel = lightModel;
    }

    /**
     * 简单对话统一使用轻量模型，生成课件等重任务再单独指定强模型。
     */
    private ChatClient.ChatClientRequestSpec lightPrompt() {
        return chatClient.prompt()
                .options(DashScopeChatOptions.builder().withModel(lightModel).build());
    }

    private String loadPrompt(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            return resource.getContentAsString(StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            log.warn("提示词加载失败 {}，使用默认引导", path, e);
            return "";
        }
    }

    /** 课堂设计技能作为前置约束，拼在具体场景提示词之前。 */
    private String skillPrefix() {
        return classroomDesignSkill.isEmpty()
                ? ""
                : classroomDesignSkill.replace("{{language}}", AppLocale.languageName()) + "\n\n";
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
        prepConversationService.bindContext(request.conversationId(), userId,
                request.coursewareId(), null, request.scene(), request.title(), request.topic());

        PrepTooling tooling = prepTooling(request, null, AppLocale.languageName());
        ChatClient.ChatClientRequestSpec spec = lightPrompt()
                .system(buildPrepPrompt(request.topic(), request.coursewareName(), request.scene(),
                        request.teacherOptions()))
                .messages(history)
                .user(request.question());
        if (tooling.hasTools()) {
            spec = spec.tools(classroomTeachingTools).toolContext(tooling.context());
        }
        String answer = spec.call().content();

        String text = answer == null ? "" : answer.trim();
        List<String> suggestions = prepSuggestions(request.topic(), request.coursewareName(),
                request.scene(), history, text);
        int skills = tooling.session() == null ? 0 : tooling.session().skillCalls();
        int knowledge = tooling.session() == null ? 0 : tooling.session().knowledgeCalls();
        if (!text.isEmpty()) {
            prepConversationService.append(request.conversationId(), userId, request.title(),
                    request.topic(), "assistant", text, suggestions, skills, knowledge);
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
            prepConversationService.bindContext(request.conversationId(), userId,
                    request.coursewareId(), null, request.scene(), request.title(), request.topic());

            StringBuilder answer = new StringBuilder();
            AtomicBoolean closed = new AtomicBoolean(false);
            String language = AppLocale.languageName();
            PrepTooling tooling = prepTooling(request,
                    (event, payload) -> sendQuietly(emitter, event, payload, closed), language);
            ThinkingStep understand = new ThinkingStep("understand",
                    localized(language, "理解问题", "Understand the question", "質問を理解"),
                    localized(language,
                            "分析问题意图，并结合当前课堂上下文准备回答",
                            "Analyze the question and prepare the answer with the current classroom context",
                            "質問の意図を分析し、現在の授業コンテキストをもとに回答を準備します"),
                    "done");
            sendQuietly(emitter, "step", understand, closed);
            ChatClient.ChatClientRequestSpec spec = lightPrompt()
                    .system(buildPrepPrompt(request.topic(), request.coursewareName(), request.scene(),
                        request.teacherOptions()))
                    .messages(history)
                    .user(request.question());
            if (tooling.hasTools()) {
                spec = spec.tools(classroomTeachingTools).toolContext(tooling.context());
            }
            Flux<String> flux = spec.stream().content();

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
                        List<String> suggestions = prepSuggestions(request.topic(), request.coursewareName(),
                                request.scene(), history, text);
                        int skills = tooling.session() == null ? 0 : tooling.session().skillCalls();
                        int knowledge = tooling.session() == null ? 0 : tooling.session().knowledgeCalls();
                        boolean willGenerate = shouldGenerate(request, text);
                        boolean willParse = !willGenerate && shouldParseCourseware(request, text);
                        List<ThinkingStep> steps = buildThinkingSteps(language, tooling.session(), understand,
                                willGenerate, willParse, knowledge);
                        if (!text.isEmpty()) {
                            // 次数随消息落库，历史对话回放时才能还原每条气泡的调用统计
                            prepConversationService.append(request.conversationId(), userId, request.title(),
                                    request.topic(), "assistant", text, suggestions, skills, knowledge, steps);
                        }
                        if (tooling.session() != null) {
                            sendQuietly(emitter, "stats", Map.of(
                                    "skills", skills,
                                    "knowledge", knowledge), closed);
                        }
                        sendQuietly(emitter, "steps", Map.of("items", steps), closed);
                        sendQuietly(emitter, "suggestions", Map.of("items", suggestions), closed);
                        if (willGenerate) {
                            sendQuietly(emitter, "generate",
                                    Map.of("topic", request.topic() == null ? "" : request.topic(),
                                            "title", request.title() == null ? "" : request.title()), closed);
                        } else if (willParse) {
                            // 课件入口不重新生成课件，确认后改为开始解析课堂流程
                            sendQuietly(emitter, "parse",
                                    Map.of("coursewareId", request.coursewareId()), closed);
                        }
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
     * 学生确认生成课件时模型会输出固定话术，据此通知前端触发 AI 生成。
     * 只在按主题备课的场景触发：课件入口已有课件，搜索场景绑定的是用户选中的课件，都不允许覆盖。
     */
    private boolean shouldGenerate(PrepChatRequest request, String text) {
        if (text == null || !text.contains("正在为您生成")) {
            return false;
        }
        if ("search".equalsIgnoreCase(request.scene())) {
            return false;
        }
        return request.coursewareName() == null || request.coursewareName().isBlank();
    }

    /**
     * 课件入口：学生在对话里确认开始解析课件后，通知前端开始构建课堂流程，
     * 不重新生成或覆盖原课件。搜索场景不受此触发影响。
     */
    private boolean shouldParseCourseware(PrepChatRequest request, String text) {
        if (text == null || !text.contains("正在解析课件")) {
            return false;
        }
        if ("search".equalsIgnoreCase(request.scene())) {
            return false;
        }
        return request.coursewareId() != null
                && request.coursewareName() != null && !request.coursewareName().isBlank();
    }

    private List<ThinkingStep> buildThinkingSteps(String language, ClassroomToolSession session,
                                                  ThinkingStep understand, boolean willGenerate,
                                                  boolean willParse, int knowledge) {
        List<ThinkingStep> steps = new ArrayList<>();
        steps.add(understand);
        if (session != null) {
            steps.addAll(session.steps());
        }
        steps.add(new ThinkingStep("organize",
                localized(language, "组织回答", "Compose the answer", "回答を組み立てる"),
                knowledge > 0
                        ? localized(language,
                        "结合检索到的课件片段与当前页内容组织回答",
                        "Compose the answer with the retrieved courseware snippets and current page",
                        "検索した教材の抜粋と現在のページ内容をもとに回答を組み立てます")
                        : localized(language,
                        "结合当前课堂上下文组织回答",
                        "Compose the answer with the current classroom context",
                        "現在の授業コンテキストをもとに回答を組み立てます"),
                "done"));
        if (willGenerate) {
            steps.add(new ThinkingStep("generate",
                    localized(language, "生成课件", "Generate courseware", "教材を生成"),
                    localized(language,
                            "根据课程主题与学习背景生成教学大纲、幻灯片与配图",
                            "Create the outline, slides and illustrations from the topic and learner background",
                            "テーマと学習背景からシラバス・スライド・挿絵を生成します"),
                    "done"));
        }
        if (willParse) {
            steps.add(new ThinkingStep("parse",
                    localized(language, "解析课件", "Parse courseware", "教材を解析"),
                    localized(language,
                            "读取课件内容并生成课堂中的聚光与讲稿流程",
                            "Read the courseware and build the classroom spotlight and narration flow",
                            "教材の内容を読み取り、授業用のスポットと講義の流れを生成します"),
                    "done"));
        }
        return steps;
    }

    private String localized(String language, String zh, String en, String ja) {
        if ("English".equals(language)) {
            return en;
        }
        if ("日本語".equals(language)) {
            return ja;
        }
        return zh;
    }

    /**
     * 课件备课场景下注册 Spring AI 技能工具；没有课件时不注册。
     */
    private PrepTooling prepTooling(PrepChatRequest request,
                                    BiConsumer<String, Map<String, Object>> events,
                                    String language) {
        if (request.courseId() == null) {
            return new PrepTooling(false, Map.of(), null);
        }
        ClassroomToolSession session = new ClassroomToolSession(
                request.courseId(), request.pageNo(), request.totalPages(), events, language);
        return new PrepTooling(true, session.toToolContext(), session);
    }

    private record PrepTooling(boolean hasTools, Map<String, Object> context,
                               ClassroomToolSession session) {
    }

    private static final Pattern ACTION_PATTERN = Pattern.compile("\\[\\[actions:([^]]*)]]");
    private static final Set<String> HELP_ACTIONS = Set.of("courseware", "teacher", "prep");

    /**
     * 阿优悬浮助手：平台使用答疑。
     * 模型在回答末尾追加 [[actions:xxx]] 标记需要展示的入口，这里解析并剥离。
     */
    public HelpChatResponse helpReply(String question) {
        String answer = lightPrompt()
                .system(buildHelpPrompt())
                .user(question)
                .call()
                .content();
        String text = answer == null ? "" : answer.trim();
        List<String> actions = new ArrayList<>();
        Matcher matcher = ACTION_PATTERN.matcher(text);
        if (matcher.find()) {
            for (String id : matcher.group(1).split("[,，\\s]+")) {
                String key = id.trim().toLowerCase();
                if (HELP_ACTIONS.contains(key) && !actions.contains(key)) {
                    actions.add(key);
                }
            }
            text = matcher.replaceAll("").trim();
        }
        if (text.isBlank()) {
            text = switch (AppLocale.languageName()) {
                case "English" -> "I'm Ayou, the STO platform assistant. I can help with smart lesson prep, "
                        + "courseware management, favorites and the class flow.";
                case "日本語" -> "こんにちは、STO プラットフォームの使い方ガイド・アユです。"
                        + "スマート授業準備、教材管理、お気に入り、授業の流れについてご案内します。";
                default -> "我是阿优，STO 平台的 AI 使用助手，可以帮你了解智能备课、课件管理、收藏和上课流程。";
            };
        }
        return new HelpChatResponse(text, actions);
    }

    private String buildHelpPrompt() {
        return helpSkill.replace("{{language}}", AppLocale.languageName());
    }

    /**
     * 把学生输入的主题概括成用于对话标题的短标题。
     * 关键约束：必须保留核心对象与限定词，不能把「Java 线程池」概括成「Java 编程」，
     * 否则这个标题会同时用于课件主题，导致生成内容跑偏。
     */
    public String summarizeTopic(String topic) {
        String source = stripTopicExtension(topic);
        if (source.isBlank()) {
            return "STO 智能课堂";
        }
        // 本身已经很短的主题直接沿用，避免模型把专有名词概括成大类别
        if (source.length() <= 14) {
            return shortenTitle(source);
        }
        String prompt = "请把下面的课程主题概括成一个中文短标题，要求：\n"
                + "1. 长度 8-14 个汉字；\n"
                + "2. 必须保留主题里的核心对象与限定词（技术名、场景、范围），"
                + "例如「Java 线程池的实现原理与实战」应概括为「Java 线程池原理」，"
                + "绝不能概括成「Java 编程」这类泛化大类；\n"
                + "3. 英文术语（如 MyBatis、Redis）整体保留，不要拆开或截断；\n"
                + "4. 只输出标题本身，不要引号、书名号、标点、扩展名或解释。\n主题：" + source;
        try {
            String title = lightPrompt().user(prompt).call().content();
            if (title == null || title.isBlank()) {
                return shortenTitle(source);
            }
            String cleaned = title.trim().replaceAll("[\"“”《》'。，、\\n]", "");
            return shortenTitle(cleaned);
        } catch (Exception e) {
            log.warn("主题概括失败: {}", e.getMessage());
            return shortenTitle(source);
        }
    }

    /**
     * 去掉课件名里的扩展名，避免 AI 把「.pptx」也写进标题。
     */
    private String stripTopicExtension(String topic) {
        String value = topic == null ? "" : topic.trim();
        return value.replaceFirst("\\.[A-Za-z0-9]{1,6}$", "");
    }

    /**
     * 标题控制在 14 字以内，避免把中文词或英文术语从中间截断（如「MyBatis核心配」）。
     */
    private String shortenTitle(String title) {
        String value = title == null ? "" : title.trim();
        return value.length() <= 14 ? value : value.substring(0, 14).trim();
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

    private List<String> prepSuggestions(String topic, String coursewareName, String scene,
                                         List<Message> history, String answer) {
        if ("search".equalsIgnoreCase(scene)) {
            // 智能搜索：围绕选课和选老师给出候选
            return List.of("想找耐心细致的老师", "推荐入门课程", "这些课适合什么基础");
        }
        if (coursewareName != null && !coursewareName.isBlank()) {
            // 课件入口：只在开场引导时给出固定候选，后续对话不再给选项
            return history.isEmpty()
                    ? List.of("开始解析课件", "先看看课件内容")
                    : List.of();
        }
        return generateSuggestions(topic, answer);
    }

    private String buildPrepPrompt(String topic, String coursewareName, String scene,
                                   String teacherOptions) {
        String prompt;
        if ("search".equalsIgnoreCase(scene)) {
            prompt = buildSearchPrompt(topic, teacherOptions);
        } else if (coursewareName != null && !coursewareName.isBlank()) {
            prompt = buildCoursewarePrompt(topic, coursewareName.trim());
        } else {
            prompt = buildPrepPrompt(topic);
        }
        return prompt.replace("{{language}}", AppLocale.languageName());
    }

    /**
     * 智能搜索场景：对话只用于推荐课程和老师，不追问学习背景。
     */
    private String buildSearchPrompt(String topic, String teacherOptions) {
        String teachers = (teacherOptions == null || teacherOptions.isBlank())
                ? ""
                : "【可推荐的真实老师】\n" + teacherOptions.trim() + "\n"
                + "推荐老师时只能从这份名单里选，结合老师的性格标签说明他适合什么样的学生；"
                + "不要编造名单外的老师、姓名或经历。\n\n";
        return searchGuideSkill
                .replace("{{teachers}}", teachers)
                .replace("{{topic}}", topic);
    }

    /**
     * 课件入口的引导：只确认是否开始解析课件，不追问学习背景。
     */
    private String buildCoursewarePrompt(String topic, String coursewareName) {
        return skillPrefix() + coursewareGuideSkill
                .replace("{{coursewareName}}", coursewareName)
                .replace("{{topic}}", topic);
    }

    private String buildPrepPrompt(String topic) {
        return skillPrefix() + prepGuideSkill.replace("{{topic}}", topic);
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
        StringBuilder chunkText = new StringBuilder();
        if (chunks.isEmpty()) {
            chunkText.append("本次未检索到相关课件片段。请明确告知学生该问题超出本课范围，")
                    .append("不要用通用知识冒充课程内容。");
        } else {
            for (RetrievedChunk chunk : chunks) {
                chunkText.append("[第").append(chunk.pageNo()).append("页");
                if (chunk.chapter() != null && !chunk.chapter().isBlank()) {
                    chunkText.append(" · ").append(chunk.chapter());
                }
                chunkText.append("]\n").append(chunk.content()).append("\n\n");
            }
        }
        return qaSystemSkill
                .replace("{{courseName}}", courseName)
                .replace("{{language}}", AppLocale.languageName())
                .replace("{{chunks}}", chunkText.toString().trim());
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
