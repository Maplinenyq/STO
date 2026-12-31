package com.sto.module.courseware.generate;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SlideTemplateRegistryTest {

    private static SlideBlock block(String title, String code) {
        return new SlideBlock(title, "detail", code, List.of());
    }

    @Test
    void shouldResolveValidLayoutByKindAndBlockCount() {
        List<SlideBlock> two = List.of(block("A", ""), block("B", ""));
        List<SlideBlock> three = List.of(block("A", ""), block("B", ""), block("C", ""));

        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.COMPARE_TWO_COL,
                SlidePage.KIND_CONCEPT, two)).isEqualTo(SlideTemplateRegistry.COMPARE_TWO_COL);
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.PROCESS_STEPS,
                SlidePage.KIND_PRACTICE, three)).isEqualTo(SlideTemplateRegistry.PROCESS_STEPS);
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.STAT_CARDS,
                SlidePage.KIND_SUMMARY, two)).isEqualTo(SlideTemplateRegistry.STAT_CARDS);
    }

    @Test
    void shouldRejectUnknownOrMismatchedLayout() {
        List<SlideBlock> two = List.of(block("A", ""), block("B", ""));

        assertThat(SlideTemplateRegistry.resolve("", SlidePage.KIND_CONCEPT, two)).isEmpty();
        assertThat(SlideTemplateRegistry.resolve("not-a-layout", SlidePage.KIND_CONCEPT, two)).isEmpty();
        // 左右对比只允许 concept，且必须恰好 2 块
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.COMPARE_TWO_COL,
                SlidePage.KIND_SUMMARY, two)).isEmpty();
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.COMPARE_TWO_COL,
                SlidePage.KIND_CONCEPT, List.of(block("A", "")))).isEmpty();
        // code-focus 必须至少有一块带代码
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.CODE_FOCUS,
                SlidePage.KIND_EXAMPLE, two)).isEmpty();
        assertThat(SlideTemplateRegistry.resolve(SlideTemplateRegistry.CODE_FOCUS,
                SlidePage.KIND_EXAMPLE, List.of(block("A", "int a = 1;"), block("B", ""))))
                .isEqualTo(SlideTemplateRegistry.CODE_FOCUS);
    }

    @Test
    void promptCatalogShouldListAllTemplates() {
        String catalog = SlideTemplateRegistry.promptCatalog();

        assertThat(catalog).contains(
                SlideTemplateRegistry.COMPARE_TWO_COL,
                SlideTemplateRegistry.PROCESS_STEPS,
                SlideTemplateRegistry.CODE_FOCUS,
                SlideTemplateRegistry.STAT_CARDS,
                SlideTemplateRegistry.SUMMARY_TAKEAWAYS);
    }

}
