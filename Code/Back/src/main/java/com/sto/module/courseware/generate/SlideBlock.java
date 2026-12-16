package com.sto.module.courseware.generate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 一个大块：小标题 + 一段详细说明 + 若干条短要点（+ 可选代码行）。
 * "两个点一大块"的排版单元，比碎要点承载更完整的信息。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SlideBlock(String title, String detail, String code, List<String> bullets) {

    public SlideBlock {
        title = title == null ? "" : title.trim();
        detail = detail == null ? "" : detail.trim();
        code = code == null ? "" : code.trim();
        bullets = bullets == null ? List.of()
                : bullets.stream().filter(b -> b != null && !b.isBlank()).map(String::trim).toList();
    }

    /** 没有要点列表时的简写。 */
    public SlideBlock(String title, String detail, String code) {
        this(title, detail, code, List.of());
    }

    public boolean hasCode() {
        return !code.isEmpty();
    }

    public boolean hasBullets() {
        return !bullets.isEmpty();
    }
}
