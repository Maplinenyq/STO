package com.sto.module.courseware.generate;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.common.i18n.AppLocale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 课件大纲生成：强模型一次性产出语义大纲（标题 + 每页要点 + 讲者提示），
 * 失败时做一次「修复重试」，仍失败则退回通用骨架，保证课堂流程不中断。
 */
@Slf4j
@Service
public class SlideOutlineService {

    private static final int MAX_PAGES = 14;
    private static final int MAX_POINTS = 6;

    /** 每份课件随机挑一种讲解思路与信息密度，避免每次生成结构千篇一律。 */
    private static final List<String> STYLES = List.of(
            "用真实场景切入：先抛出一个具体场景或故障现象，再引出概念与解法",
            "用对比讲解：把相近概念或两种做法并列对照，突出差异与取舍",
            "用步骤拆解：按操作步骤逐步推进，每一步说明为什么这么做",
            "用类比讲解：先用生活化类比建立直觉，再落到专业术语与实现",
            "用问题驱动：每章以一个问题开场，回答问题的过程就是讲解过程");
    private static final List<String> RHYTHMS = List.of(
            "每页多用 2 块，把每个知识点讲深讲透",
            "每页在 3-4 块之间，信息密度偏高，并列要点多一些",
            "块数不固定，按内容自然在 2-5 块之间浮动，有的页深讲有的页并列");

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final String promptTemplate;
    private final String strongModel;

    public SlideOutlineService(ChatClient.Builder chatClientBuilder,
                               ObjectMapper objectMapper,
                               @Value("${sto.ai.model.strong:qwen-max}") String strongModel) {
        this.chatClient = chatClientBuilder.build();
        this.objectMapper = objectMapper;
        this.strongModel = strongModel;
        this.promptTemplate = load("prompts/slide-outline-skill.md");
    }

    public SlideDeck generate(String topic, String title, String profile) {
        String prompt = buildPrompt(topic, title, profile);
        // 首次用较高温度换来结构上的差异；重试时降温，优先保证 JSON 合法
        double temperature = 0.9 + ThreadLocalRandom.current().nextDouble() * 0.3;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                String raw = call(prompt, attempt, attempt == 1 ? temperature : 0.4);
                SlideDeck deck = parse(raw);
                if (deck != null && !deck.pages().isEmpty()) {
                    return normalize(deck, topic, title);
                }
            } catch (Exception e) {
                log.warn("课件大纲第 {} 次生成失败: {}", attempt, e.getMessage());
            }
        }
        log.warn("课件大纲生成失败，使用通用骨架兜底：{}", topic);
        return fallbackDeck(topic, title);
    }

    private String call(String prompt, int attempt, double temperature) {
        String userPrompt = attempt == 1
                ? prompt
                : prompt + "\n\n【注意】上一次输出不是合法 JSON。这次只输出一个 JSON 对象，"
                + "不要 markdown 代码块、不要解释、不要省略号，字符串内部不要出现未转义的双引号。";
        String content = chatClient.prompt()
                .options(DashScopeChatOptions.builder()
                        .withModel(strongModel)
                        .withTemperature(temperature)
                        .build())
                .user(userPrompt)
                .call()
                .content();
        return content == null ? "" : content;
    }

    private String buildPrompt(String topic, String title, String profile) {
        // 不再拼 classroom-design-skill：里面的引导对话/开场白规则会把大纲主题带偏成入门课
        String base = promptTemplate
                .replace("{{topic}}", safe(topic))
                .replace("{{title}}", safe(title))
                .replace("{{profile}}", safe(profile))
                .replace("{{difficulty}}", difficultyOf(profile))
                .replace("{{language}}", AppLocale.languageName())
                .replace("{{templates}}", SlideTemplateRegistry.promptCatalog());
        int pages = 10 + ThreadLocalRandom.current().nextInt(5);
        String style = STYLES.get(ThreadLocalRandom.current().nextInt(STYLES.size()));
        String rhythm = RHYTHMS.get(ThreadLocalRandom.current().nextInt(RHYTHMS.size()));
        StringBuilder prompt = new StringBuilder(base)
                .append("\n\n【本次生成偏好（在满足上面所有规则的前提下遵循）】\n")
                .append("- 讲解主线：").append(style).append("\n")
                .append("- 信息密度：").append(rhythm).append("\n")
                .append("- 本次总页数：").append(pages).append(" 页\n")
                .append("- 内容页优先使用版式目录里最贴合的 layout；没有把握时留空，不要硬套。\n")
                .append("- 页面标题与章节名换一种说法，不要每次都用「核心概念」「动手示例」这类通用标题，要贴合本次主题的具体内容。");
        return prompt.toString();
    }

    private SlideDeck parse(String raw) {
        String json = cleanJson(raw);
        if (json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, SlideDeck.class);
        } catch (Exception e) {
            log.warn("课件大纲 JSON 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /** 剥掉 markdown 代码块、前后解释文字与尾逗号，尽量把 JSON 捞出来。 */
    private String cleanJson(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();
        if (text.startsWith("```")) {
            int firstLineEnd = text.indexOf('\n');
            text = firstLineEnd > 0 ? text.substring(firstLineEnd + 1) : text;
            int fenceEnd = text.lastIndexOf("```");
            if (fenceEnd >= 0) {
                text = text.substring(0, fenceEnd);
            }
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            text = text.substring(start, end + 1);
        }
        return text.replaceAll(",\\s*([}\\]])", "$1").trim();
    }

    /** 结构兜底：补齐封面、限制页数与要点数量、清掉模型爱加的编号前缀。 */
    private SlideDeck normalize(SlideDeck deck, String topic, String title) {
        List<SlidePage> pages = new ArrayList<>();
        for (SlidePage page : deck.pages()) {
            List<String> points = new ArrayList<>();
            for (String point : page.points()) {
                String cleaned = stripBullet(point);
                if (!cleaned.isBlank()) {
                    points.add(cleaned.length() > 60 ? cleaned.substring(0, 60) : cleaned);
                }
                if (points.size() >= MAX_POINTS) {
                    break;
                }
            }
            List<SlideBlock> blocks = sanitizeBlocks(page.blocks());
            String layout = SlideTemplateRegistry.resolve(page.layout(), page.kind(), blocks);
            pages.add(new SlidePage(page.kind(), page.title().trim(), points,
                    blocks, sanitizeImagePrompt(page), page.note(), layout));
            if (pages.size() >= MAX_PAGES) {
                break;
            }
        }
        if (pages.isEmpty()) {
            return fallbackDeck(topic, title);
        }
        if (!SlidePage.KIND_COVER.equals(pages.get(0).kind())) {
            pages.add(0, cover(topic, title));
        }
        String deckTitle = isBlank(deck.title()) ? defaultTitle(title, topic) : deck.title().trim();
        String subtitle = isBlank(deck.subtitle()) ? "由 STO 小枫助教智能生成" : deck.subtitle().trim();
        return new SlideDeck(deckTitle, subtitle, pages);
    }

    private String stripBullet(String point) {
        if (point == null) {
            return "";
        }
        return point.replaceAll("^[\\s•·\\-*]+", "")
                .replaceAll("^[0-9一二三四五六七八九十]+[.、)）]\\s*", "")
                .trim();
    }

    /** blocks 内容兜底：截断过长字段、丢弃空块，每页最多保留 5 个大块（2-5 是合法排版范围）。 */
    private List<SlideBlock> sanitizeBlocks(List<SlideBlock> blocks) {
        List<SlideBlock> result = new ArrayList<>();
        if (blocks == null) {
            return result;
        }
        for (SlideBlock block : blocks) {
            if (block == null || isBlank(block.title())) {
                continue;
            }
            String code = block.code() == null ? "" : block.code().trim();
            if (code.length() > 1000) {
                code = code.substring(0, 1000);
            }
            List<String> bullets = block.bullets() == null ? List.of() : block.bullets().stream()
                    .filter(b -> b != null && !b.isBlank())
                    .limit(3)
                    .map(b -> clamp(b, 30))
                    .toList();
            result.add(new SlideBlock(clamp(block.title(), 30),
                    clamp(block.detail() == null ? "" : block.detail(), 240), code, bullets));
            if (result.size() >= 5) {
                break;
            }
        }
        return result;
    }

    /** 只有 cover/section 页保留配图提示词，其他页丢弃以控制出图成本。 */
    private String sanitizeImagePrompt(SlidePage page) {
        boolean allowed = SlidePage.KIND_COVER.equals(page.kind())
                || SlidePage.KIND_SECTION.equals(page.kind());
        if (!allowed) {
            return "";
        }
        String prompt = clamp(page.imagePrompt(), 300);
        if (!prompt.isBlank()) {
            return prompt;
        }
        // 模型偶尔漏写 cover/section 的配图提示词，这里补一个通用提示词，保证每章都有插画
        String subject = safe(page.title());
        if (subject.isBlank()) {
            subject = SlidePage.KIND_COVER.equals(page.kind()) ? "a course cover" : "a course chapter";
        }
        if (subject.length() > 60) {
            subject = subject.substring(0, 60);
        }
        return "flat vector illustration representing " + subject
                + ", clean minimal style, soft color palette, on pure white background, no shadow, no border, no text";
    }

    /** 按学生要求改写单页：只返回一页 JSON，其余页保持不动。 */
    public SlidePage revisePage(SlidePage current, String instruction, String topic) {
        String pageJson;
        try {
            pageJson = objectMapper.writeValueAsString(current);
        } catch (Exception e) {
            throw new IllegalStateException("页面序列化失败", e);
        }
        String prompt = """
                你是 STO 在线学习平台的课程设计专家，现在只需要改写一页幻灯片。
                课程主题：%s
                当前页 JSON：%s
                学生的修改要求：%s

                只输出修改后的单个页面 JSON 对象，字段与当前页完全一致，不要输出数组、markdown 代码块或解释文字。
                要求：kind 与 layout 保持不变（当前页 layout 为空就继续留空）；除学生要求修改的部分外，其余内容尽量保持原样；
                每块 detail 80-120 字、bullets 2-3 条（每条 12-20 字，块数多时可减少）；
                全部使用中文，专业术语保留英文，不要编造不存在的知识点。
                """.formatted(topic, pageJson, instruction);
        SlidePage revised = parsePage(call(prompt, 1, 0.7));
        String kind = isBlank(revised.kind()) ? current.kind() : revised.kind();
        List<SlideBlock> blocks = sanitizeBlocks(revised.blocks());
        String layout = SlideTemplateRegistry.resolve(current.layout(), kind, blocks);
        return new SlidePage(
                kind,
                clamp(revised.title(), 30),
                revised.points().stream().limit(MAX_POINTS).toList(),
                blocks,
                sanitizeImagePrompt(revised),
                revised.note(),
                layout);
    }

    /**
     * 新增与当前页语义相关的一页：以课程主题、全部页标题和前后页为上下文，
     * 让模型生成「当前页的延伸或补充」，而不是把当前页再复述一遍。
     *
     * @param currentIndex 当前页的 0-based 下标
     * @param hint         学生的补充方向，可为空
     */
    public SlidePage createRelatedPage(SlideDeck deck, int currentIndex, String hint) {
        SlidePage current = deck.pages().get(currentIndex);
        SlidePage prev = currentIndex > 0 ? deck.pages().get(currentIndex - 1) : null;
        SlidePage next = currentIndex + 1 < deck.pages().size() ? deck.pages().get(currentIndex + 1) : null;
        String titles = deck.pages().stream()
                .map(page -> "- " + (page.title() == null ? "" : page.title()))
                .collect(Collectors.joining("\n"));
        String prompt = """
                你是 STO 在线学习平台的课程设计专家，现在要为课件补上一页新幻灯片。
                课程主题：%s
                已有全部页面标题（新页不得与它们重复或换汤不换药）：
                %s
                前一页 JSON：%s
                当前页 JSON：%s
                后一页 JSON：%s
                补充方向（可能为空，为空时自行判断最值得补充的角度）：%s

                只输出新增的单个页面 JSON 对象，字段与现有页完全一致，不要输出数组、markdown 代码块或解释文字。
                要求：新页是当前页的延伸、举例、练习或深入补充，内容必须与当前页语义相关且不与已有页重复；
                kind 只能从 concept / example / practice 中选，不要用 cover / section / summary；
                blocks 2-4 块，每块 detail 80-120 字、bullets 2-3 条（每条 12-20 字）；
                layout 可选，从下方版式目录里按内容选择（只能选 kind 允许的），没有把握时留空；
                imagePrompt 留空字符串；全部使用中文，专业术语保留英文，不要编造不存在的知识点。

                %s
                """.formatted(deck.title(), titles, toJson(prev), toJson(current), toJson(next),
                hint == null ? "" : hint.trim(), SlideTemplateRegistry.promptCatalog());
        SlidePage created = parsePage(call(prompt, 1, 0.8));
        String title = clamp(created.title(), 30);
        if (title.isBlank()) {
            // SlideDeck 构造器会静默丢掉空标题页，必须在这里拦住
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "新页生成失败，请再试一次");
        }
        String kind = SlidePage.normalizeKind(created.kind());
        if (SlidePage.KIND_COVER.equals(kind) || SlidePage.KIND_SECTION.equals(kind)
                || SlidePage.KIND_SUMMARY.equals(kind)) {
            kind = SlidePage.KIND_CONCEPT;
        }
        List<String> points = created.points() == null ? List.of()
                : created.points().stream().limit(MAX_POINTS).toList();
        // 新增页不触发万相配图，避免为一张图同步阻塞几十秒
        List<SlideBlock> blocks = sanitizeBlocks(created.blocks());
        String layout = SlideTemplateRegistry.resolve(created.layout(), kind, blocks);
        return new SlidePage(kind, title, points, blocks, "", created.note(), layout);
    }

    private String toJson(SlidePage page) {
        if (page == null) {
            return "（无）";
        }
        try {
            return objectMapper.writeValueAsString(page);
        } catch (Exception e) {
            return "（无）";
        }
    }

    private SlidePage parsePage(String raw) {
        try {
            return objectMapper.readValue(cleanJson(raw), SlidePage.class);
        } catch (Exception e) {
            throw new IllegalStateException("页面解析失败", e);
        }
    }

    private String clamp(String text, int max) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }

    private SlideDeck fallbackDeck(String topic, String title) {
        String subject = isBlank(topic) ? "本课主题" : topic.trim();
        List<SlidePage> pages = new ArrayList<>();
        pages.add(cover(subject, title));
        pages.add(new SlidePage(SlidePage.KIND_CONCEPT, "本课目标", List.of(), List.of(
                new SlideBlock("建立整体脉络",
                        "先了解" + subject + "在整个知识体系中的位置，梳理本课要解决的几个核心问题，形成清晰的学习地图。", ""),
                new SlideBlock("掌握核心做法",
                        "理解关键概念的定义与职责划分，动手完成一个可运行的基础示例，把抽象原理落到具体操作上。", "")), "", "先建立整体印象"));
        pages.add(new SlidePage(SlidePage.KIND_CONCEPT, "核心概念", List.of(), List.of(
                new SlideBlock("关键术语与定义",
                        "逐个解释本课涉及的核心术语，说明每个概念的职责边界，以及它们之间如何协作配合。", ""),
                new SlideBlock("常见误区提醒",
                        "整理初学者最容易混淆或出错的地方，通过正反对比帮助你在实践中避开这些坑。", "")), "", "逐个解释术语"));
        pages.add(new SlidePage(SlidePage.KIND_EXAMPLE, "动手示例", List.of(), List.of(
                new SlideBlock("从零搭建示例",
                        "从创建项目开始，一步步完成一个最小可运行示例，每一步都解释它在整体中的作用。", ""),
                new SlideBlock("运行与验证",
                        "运行示例并观察输出结果，对照预期验证行为是否正确，理解每行代码带来的变化。", "")), "", "边写边讲"));
        pages.add(new SlidePage(SlidePage.KIND_PRACTICE, "课堂练习", List.of(), List.of(
                new SlideBlock("修改并观察",
                        "在示例基础上修改参数或逻辑，观察运行结果的变化，体会每个改动背后的设计意图。", ""),
                new SlideBlock("处理边界情况",
                        "尝试构造一个极端输入或异常场景，思考并实现对应的处理方式，巩固理解。", "")), "", "留出独立思考时间"));
        pages.add(new SlidePage(SlidePage.KIND_SUMMARY, "总结", List.of(), List.of(
                new SlideBlock("回顾关键点",
                        "一起回顾本课的几个关键结论，把零散的知识点串成完整的知识链条，加深记忆。", ""),
                new SlideBlock("下一步建议",
                        "整理容易出错的地方并给出避坑建议，推荐下一步可以深入的方向与练习方式。", "")), "", "提醒课后复习"));
        return new SlideDeck(defaultTitle(title, subject), "由 STO 小枫助教智能生成", pages);
    }

    private SlidePage cover(String topic, String title) {
        String subject = isBlank(title) ? (isBlank(topic) ? "STO 智能课堂" : topic.trim()) : title.trim();
        String imagePrompt = "flat vector illustration representing " + clamp(subject, 40)
                + ", clean minimal style, soft color palette, on pure white background, no shadow, no border, no text";
        return new SlidePage(SlidePage.KIND_COVER, subject, List.of("由 STO 小枫助教智能生成"), List.of(),
                imagePrompt, null);
    }

    private String defaultTitle(String title, String topic) {
        if (!isBlank(title)) {
            return title.trim();
        }
        if (!isBlank(topic)) {
            return topic.trim().length() > 20 ? topic.trim().substring(0, 20) : topic.trim();
        }
        return "STO 智能课堂";
    }

    /** 按学生背景给一个可执行的难度指令，避免模型忽略背景信息。 */
    private String difficultyOf(String profile) {
        String text = profile == null ? "" : profile;
        if (text.matches("(?s).*(零基础|没学过|没接触|不了解|初学|刚入门).*")) {
            return "学生接近零基础：多用生活中的类比，少用术语，先讲清楚为什么需要它";
        }
        if (text.matches("(?s).*(熟练|精通|经常用|做过项目|有经验).*")) {
            return "学生基础较好：补充原理、边界情况、性能与最佳实践，减少入门铺垫";
        }
        if (text.matches("(?s).*(了解|听过|学过|知道一些|有点基础).*")) {
            return "学生了解基本概念：重点补原理、易错点和实操细节";
        }
        return "按入门到进阶的通用节奏推进，先讲清楚再深入";
    }

    private String load(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            log.warn("提示词加载失败 {}", path);
            return "";
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
