package com.sto.module.courseware.generate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 一套课件的语义结构：大模型先产出大纲，再由代码渲染成 pptx。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SlideDeck(String title, String subtitle, List<SlidePage> pages) {

    public SlideDeck {
        pages = pages == null ? List.of()
                : pages.stream().filter(p -> p != null && p.title() != null && !p.title().isBlank()).toList();
    }

    public int pageCount() {
        return pages.size();
    }
}
