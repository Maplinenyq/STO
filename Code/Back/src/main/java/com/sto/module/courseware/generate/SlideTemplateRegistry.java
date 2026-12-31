package com.sto.module.courseware.generate;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 课件版式模板目录：模型只从白名单里选择 layout，具体坐标与视觉仍由 PptxSlideWriter 决定。
 * 「模板 id → 适用页类型 / 块数约束 / 给模型的使用说明」只在这里维护一份，
 * 生成提示词里的版式目录也由它导出，避免代码和提示词两处漂移。
 */
public final class SlideTemplateRegistry {

    public static final String COMPARE_TWO_COL = "concept-compare";
    public static final String PROCESS_STEPS = "process-steps";
    public static final String CODE_FOCUS = "code-focus";
    public static final String STAT_CARDS = "stats-cards";
    public static final String SUMMARY_TAKEAWAYS = "summary-takeaways";

    public record Template(String id, String name, List<String> kinds,
                           int minBlocks, int maxBlocks, boolean requiresCode,
                           String description) {
        public boolean supportsKind(String kind) {
            return kinds.contains(kind);
        }
    }

    private static final List<Template> TEMPLATES = List.of(
            new Template(COMPARE_TWO_COL, "左右对比", List.of(SlidePage.KIND_CONCEPT), 2, 2, false,
                    "把两个概念、做法或方案并列对照：blocks[0] 在左、blocks[1] 在右；"
                    + "每块 title 不超过 14 字，detail 70-110 字，bullets 2-3 条"),
            new Template(PROCESS_STEPS, "步骤流程", List.of(SlidePage.KIND_CONCEPT, SlidePage.KIND_PRACTICE), 3, 5, false,
                    "按先后顺序讲清 3-5 个步骤或流程：block.title 为步骤名（不超过 14 字），"
                    + "detail 45-80 字，bullets 2-3 条（5 步页可减少到 0-2 条）"),
            new Template(CODE_FOCUS, "代码聚焦", List.of(SlidePage.KIND_EXAMPLE), 2, 3, true,
                    "代码示例页：blocks 2-3 个，blocks[0].code 写 8-16 行完整、连贯、可运行的示例代码，"
                    + "其余块可补充片段，所有块里的 code 都会合并展示在代码窗口；"
                    + "用 \\n 换行，单行不超过 50 字，总长不超过 900 字；"
                    + "所有块都必须有 50-80 字 detail 和 2-3 条 bullets，code 不能替代讲解文字"),
            new Template(STAT_CARDS, "数据卡片", List.of(SlidePage.KIND_CONCEPT, SlidePage.KIND_SUMMARY), 2, 4, false,
                    "用 2-4 个关键数字、指标或核心术语说明问题：block.title 为数字或短词（不超过 8 字），"
                    + "detail 50-80 字解释含义，bullets 2-3 条（4 块时 1-2 条）"),
            new Template(SUMMARY_TAKEAWAYS, "总结清单", List.of(SlidePage.KIND_SUMMARY), 3, 5, false,
                    "用 3-5 条本课核心结论收束全课：block.title 为结论（不超过 14 字），"
                    + "detail 35-50 字补充说明，bullets 1-2 条")
    );

    private SlideTemplateRegistry() {
    }

    public static Optional<Template> find(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String normalized = id.trim().toLowerCase(Locale.ROOT);
        return TEMPLATES.stream().filter(t -> t.id().equals(normalized)).findFirst();
    }

    /**
     * 把模型给的 layout 收敛成可渲染的 id。
     * 不满足 kind、块数或代码要求时返回空串，由渲染器回退到通用卡片版式。
     */
    public static String resolve(String requested, String kind, List<SlideBlock> blocks) {
        Optional<Template> found = find(requested);
        if (found.isEmpty()) {
            return "";
        }
        Template template = found.get();
        if (!template.supportsKind(SlidePage.normalizeKind(kind))) {
            return "";
        }
        int blockCount = blocks == null ? 0 : blocks.size();
        if (blockCount < template.minBlocks() || blockCount > template.maxBlocks()) {
            return "";
        }
        if (template.requiresCode()
                && (blocks == null || blocks.stream().noneMatch(b -> b != null && b.hasCode()))) {
            return "";
        }
        return template.id();
    }

    /** 生成提示词里的版式目录：只给 id、适用 kind、块数和用法，不暴露渲染坐标。 */
    public static String promptCatalog() {
        StringBuilder builder = new StringBuilder();
        builder.append("【版式目录（layout 只能从下列 id 中选择；不写或留空表示通用卡片版式）】\n");
        for (Template template : TEMPLATES) {
            builder.append("- ").append(template.id()).append("（").append(template.name()).append("）：适用 kind=")
                    .append(String.join("/", template.kinds())).append("，blocks ")
                    .append(template.minBlocks());
            if (template.maxBlocks() != template.minBlocks()) {
                builder.append("-").append(template.maxBlocks());
            }
            builder.append(" 个；").append(template.description()).append('\n');
        }
        return builder.toString().trim();
    }
}
