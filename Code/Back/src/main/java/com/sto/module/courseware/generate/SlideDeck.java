package com.sto.module.courseware.generate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 一套课件的语义结构：大模型先产出大纲，再由代码渲染成 pptx。
 * cardTitle / cardSubtitle 只用于课件管理页卡片展示的短标题，不影响 PPT 内标题与章节。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SlideDeck(String title, String subtitle, List<SlidePage> pages,
                        String cardTitle, String cardSubtitle) {

    public SlideDeck {
        pages = pages == null ? List.of()
                : pages.stream().filter(p -> p != null && p.title() != null && !p.title().isBlank()).toList();
        cardTitle = cardTitle == null ? "" : cardTitle.trim();
        cardSubtitle = cardSubtitle == null ? "" : cardSubtitle.trim();
    }

    /** 旧代码与旧数据兼容：没有卡片短标题字段时留空。 */
    public SlideDeck(String title, String subtitle, List<SlidePage> pages) {
        this(title, subtitle, pages, "", "");
    }

    public int pageCount() {
        return pages.size();
    }
}
