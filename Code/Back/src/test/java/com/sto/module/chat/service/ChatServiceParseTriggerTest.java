package com.sto.module.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.chat.dto.PrepChatRequest;
import com.sto.module.chat.dto.ThinkingStep;
import com.sto.module.chat.tool.ClassroomTeachingTools;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.knowledge.service.RetrievalService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ChatServiceParseTriggerTest {

    private ChatService service() {
        return new ChatService(mock(ChatClient.Builder.class), mock(RetrievalService.class),
                mock(ChatHistoryService.class), mock(PrepConversationService.class), mock(CourseMapper.class),
                new ObjectMapper(), mock(ClassroomTeachingTools.class), "qwen-plus");
    }

    private PrepChatRequest request(String coursewareName, Long coursewareId, String scene) {
        return new PrepChatRequest("conv-a", "springAI", "开始解析课件", "springAI", coursewareName,
                1L, 1, 8, coursewareId, scene, null);
    }

    @Test
    void shouldTriggerParseOnlyForConfirmedCoursewareEntry() {
        ChatService service = service();
        String confirmed = "好的，正在解析课件并生成上课内容，请稍候…";

        assertThat((Boolean) ReflectionTestUtils.invokeMethod(service, "shouldParseCourseware",
                request("springAI.pptx", 92L, null), confirmed)).isTrue();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(service, "shouldParseCourseware",
                request("springAI.pptx", 92L, "search"), confirmed)).isFalse();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(service, "shouldParseCourseware",
                request("springAI.pptx", 92L, null), "已检测到课件，是否开始解析？")).isFalse();
        assertThat((Boolean) ReflectionTestUtils.invokeMethod(service, "shouldParseCourseware",
                request(null, null, null), confirmed)).isFalse();
    }

    @Test
    void shouldIncludeGenerateAndParseActionsInThinkingSteps() {
        ChatService service = service();
        ThinkingStep understand = new ThinkingStep("understand", "理解问题", "", "done");

        @SuppressWarnings("unchecked")
        java.util.List<ThinkingStep> generateSteps = ReflectionTestUtils.invokeMethod(service,
                "buildThinkingSteps", "中文", null, understand, true, false, 0);
        @SuppressWarnings("unchecked")
        java.util.List<ThinkingStep> parseSteps = ReflectionTestUtils.invokeMethod(service,
                "buildThinkingSteps", "中文", null, understand, false, true, 1);

        assertThat(generateSteps).extracting(ThinkingStep::id).containsExactly("understand", "organize", "generate");
        assertThat(parseSteps).extracting(ThinkingStep::id).containsExactly("understand", "organize", "parse");
        assertThat(parseSteps.get(1).detail()).contains("检索");
    }
}
