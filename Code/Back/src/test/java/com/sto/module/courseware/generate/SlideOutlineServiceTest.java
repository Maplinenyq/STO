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

}
