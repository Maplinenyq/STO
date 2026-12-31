package com.sto.module.courseware.generate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SlideOutlineServiceTest {

    private SlideOutlineService service() {
        return new SlideOutlineService(mock(ChatClient.Builder.class), new ObjectMapper(), "qwen-max");
    }

    @Test
    void shouldFallbackImagePromptForCoverAndSectionOnly() {
        SlideOutlineService service = service();

        String cover = ReflectionTestUtils.invokeMethod(service, "sanitizeImagePrompt",
                new SlidePage(SlidePage.KIND_COVER, "Java 线程池", List.of(), List.of(), "", "", ""));
        String section = ReflectionTestUtils.invokeMethod(service, "sanitizeImagePrompt",
                new SlidePage(SlidePage.KIND_SECTION, "第一章：线程基础", List.of(), List.of(), "", "", ""));
        String concept = ReflectionTestUtils.invokeMethod(service, "sanitizeImagePrompt",
                new SlidePage(SlidePage.KIND_CONCEPT, "概念", List.of(), List.of(), "should be dropped", "", ""));
        String existing = ReflectionTestUtils.invokeMethod(service, "sanitizeImagePrompt",
                new SlidePage(SlidePage.KIND_SECTION, "章节", List.of(), List.of(), "custom prompt", "", ""));

        assertThat(cover).contains("Java 线程池").contains("pure white background");
        assertThat(section).contains("第一章：线程基础").contains("no text");
        assertThat(concept).isEmpty();
        assertThat(existing).isEqualTo("custom prompt");
    }

    @Test
    void shouldKeepLongerCodeForCodeFocus() {
        String code = String.join("\n", IntStream.rangeClosed(1, 40)
                .mapToObj(i -> "int value" + i + " = " + i + ";")
                .toList());
        @SuppressWarnings("unchecked")
        List<SlideBlock> blocks = ReflectionTestUtils.invokeMethod(service(), "sanitizeBlocks",
                List.of(new SlideBlock("示例", "说明", code, List.of())));

        assertThat(blocks).hasSize(1);
        assertThat(blocks.get(0).code().length()).isGreaterThan(300).isLessThanOrEqualTo(1000);
    }

    @Test
    void shouldDetectSparsePagesAndMergeRepairedContent() {
        SlideOutlineService service = service();
        SlidePage sparse = new SlidePage(SlidePage.KIND_EXAMPLE, "示例", List.of(),
                List.of(new SlideBlock("代码示例", "", "int a = 1;", List.of()),
                        new SlideBlock("关键点", "", "", List.of())),
                "", "", SlideTemplateRegistry.CODE_FOCUS);
        @SuppressWarnings("unchecked")
        Boolean sparseFlag = ReflectionTestUtils.invokeMethod(service, "needsEnrich", sparse);
        assertThat(sparseFlag).isTrue();

        SlideBlock rich = new SlideBlock("块",
                "这是一段足够长的详细说明文字，用来验证内容丰富时不会被判定为过少，同时确保页面内容达到新的质量检查标准，"
                        + "能够清晰地说明概念、原因、做法和注意事项，并帮助学习者理解与应用。", "",
                List.of("要点一：说明具体做法", "要点二：说明边界情况"));
        SlidePage good = new SlidePage(SlidePage.KIND_CONCEPT, "概念", List.of(), List.of(rich, rich),
                "", "", "");
        @SuppressWarnings("unchecked")
        Boolean goodFlag = ReflectionTestUtils.invokeMethod(service, "needsEnrich", good);
        assertThat(goodFlag).isFalse();

        SlidePage repaired = new SlidePage(SlidePage.KIND_EXAMPLE, "示例", List.of(),
                List.of(new SlideBlock("代码示例", "修复后的详细讲解内容，说明代码的作用和关键步骤以及需要注意的边界情况。",
                                "changed code", List.of("补充要点一", "补充要点二")),
                        new SlideBlock("关键点", "修复后的关键点说明，解释如何正确使用并避免常见错误。",
                                "", List.of("补充要点三", "补充要点四"))),
                "", "", SlideTemplateRegistry.CODE_FOCUS);
        SlidePage merged = ReflectionTestUtils.invokeMethod(service, "mergeRepairedPage", sparse, repaired);
        assertThat(merged).isNotNull();
        assertThat(merged.blocks().get(0).code()).isEqualTo("int a = 1;");
        assertThat(merged.blocks().get(0).detail()).contains("修复后的详细讲解");
        assertThat(merged.blocks().get(0).bullets()).hasSize(2);
        assertThat(merged.layout()).isEqualTo(SlideTemplateRegistry.CODE_FOCUS);
    }

    @Test
    void shouldTolerateObjectPointsFromModel() {
        String raw = """
                {"kind":"example","title":"图片分类器实例","points":[{"text":"要点一"},"要点二",{"content":"要点三"}],
                 "blocks":[],"imagePrompt":"","note":"","layout":""}
                """;
        SlidePage page = ReflectionTestUtils.invokeMethod(service(), "parsePage", raw);

        assertThat(page.points()).containsExactly("要点一", "要点二", "要点三");
    }

    @Test
    void shouldRepairEmptyBlockPagesAndDropUnrepairedEmptyPages() {
        SlideOutlineService service = service();
        SlidePage empty = new SlidePage(SlidePage.KIND_EXAMPLE, "图片分类器实例", List.of(), List.of(), "", "", "");
        @SuppressWarnings("unchecked")
        Boolean emptyFlag = ReflectionTestUtils.invokeMethod(service, "needsEnrich", empty);
        assertThat(emptyFlag).isTrue();

        SlidePage repaired = new SlidePage(SlidePage.KIND_EXAMPLE, "图片分类器实例", List.of(),
                List.of(new SlideBlock("创建模型", "详细说明如何创建模型以及需要配置的参数和注意事项。", "",
                                List.of("补充要点一", "补充要点二")),
                        new SlideBlock("训练模型", "详细说明训练流程、输入输出和常见问题。", "",
                                List.of("补充要点三", "补充要点四"))),
                "", "", "");
        SlidePage merged = ReflectionTestUtils.invokeMethod(service, "mergeRepairedPage", empty, repaired);
        assertThat(merged).isNotNull();
        assertThat(merged.blocks()).hasSize(2);

        SlideDeck deck = new SlideDeck("标题", "副标题", List.of(
                new SlidePage(SlidePage.KIND_COVER, "封面", List.of(), List.of(), "", "", ""),
                empty,
                new SlidePage(SlidePage.KIND_CONCEPT, "正常页", List.of(), List.of(repaired.blocks().get(0)), "", "", "")),
                "短标题", "短副标题");
        SlideDeck cleaned = ReflectionTestUtils.invokeMethod(service, "dropEmptyContentPages", deck);
        assertThat(cleaned.pages()).hasSize(2);
        assertThat(cleaned.cardTitle()).isEqualTo("短标题");
    }

    @Test
    void shouldLimitGeneratedDeckToTwelvePages() {
        List<SlidePage> pages = new java.util.ArrayList<>();
        pages.add(new SlidePage(SlidePage.KIND_COVER, "封面", List.of(), List.of(), "", "", ""));
        for (int i = 0; i < 14; i++) {
            pages.add(new SlidePage(SlidePage.KIND_CONCEPT, "第" + i + "页", List.of(), List.of(), "", "", ""));
        }
        SlideDeck deck = new SlideDeck("课程", "副标题", pages);
        SlideDeck normalized = ReflectionTestUtils.invokeMethod(service(), "normalize", deck, "主题", "课程");

        assertThat(normalized.pages()).hasSize(12);
    }

}
