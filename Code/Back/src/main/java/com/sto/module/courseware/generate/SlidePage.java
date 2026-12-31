package com.sto.module.courseware.generate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 单页幻灯片：优先使用 blocks 大块结构（每页 2 块），points 作为旧格式兼容回退；
 * imagePrompt 非空表示该页需要配图（由通义万相生成，失败自动降级纯排版）。
 * layout 是可选版式 id（见 SlideTemplateRegistry）；留空表示使用通用卡片版式。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SlidePage(String kind, String title, List<String> points,
                        List<SlideBlock> blocks, String imagePrompt, String note, String layout) {

    public static final String KIND_COVER = "cover";
    public static final String KIND_SECTION = "section";
    public static final String KIND_CONCEPT = "concept";
    public static final String KIND_EXAMPLE = "example";
    public static final String KIND_PRACTICE = "practice";
    public static final String KIND_SUMMARY = "summary";

    public SlidePage {
        kind = normalizeKind(kind);
        points = points == null ? List.of()
                : points.stream().filter(p -> p != null && !p.isBlank()).map(String::trim).toList();
        blocks = blocks == null ? List.of()
                : blocks.stream().filter(b -> b != null && b.title() != null && !b.title().isBlank()).toList();
        imagePrompt = imagePrompt == null ? "" : imagePrompt.trim();
        layout = layout == null ? "" : layout.trim();
    }

    /** 旧代码/旧数据兼容：没有 layout 时等同于「通用版式」。 */
    public SlidePage(String kind, String title, List<String> points,
                     List<SlideBlock> blocks, String imagePrompt, String note) {
        this(kind, title, points, blocks, imagePrompt, note, "");
    }

    public boolean hasBlocks() {
        return !blocks.isEmpty();
    }

    /** 未知类型统一退化为普通要点页，避免生成出无法渲染的版面。 */
    public static String normalizeKind(String kind) {
        if (kind == null) {
            return KIND_CONCEPT;
        }
        return switch (kind.trim().toLowerCase()) {
            case KIND_COVER -> KIND_COVER;
            case KIND_SECTION -> KIND_SECTION;
            case KIND_EXAMPLE, "demo", "case" -> KIND_EXAMPLE;
            case KIND_PRACTICE, "exercise", "quiz" -> KIND_PRACTICE;
            case KIND_SUMMARY, "summary_page", "ending" -> KIND_SUMMARY;
            default -> KIND_CONCEPT;
        };
    }
}
