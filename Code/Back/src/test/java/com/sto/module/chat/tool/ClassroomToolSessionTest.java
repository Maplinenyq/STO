package com.sto.module.chat.tool;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThat;

class ClassroomToolSessionTest {

    @Test
    void shouldRecordPageAndSearchSteps() {
        List<String> events = new ArrayList<>();
        BiConsumer<String, Map<String, Object>> sink = (event, payload) -> events.add(event);
        ClassroomToolSession session = new ClassroomToolSession(1L, 1, 8, sink, "中文");

        session.turnPage(1);
        session.recordKnowledge();
        session.addSearchStep("线程池", List.of(2, 4, 2), false);

        assertThat(events).contains("page", "step");
        assertThat(session.steps()).hasSize(2);
        assertThat(session.steps().get(0).title()).contains("第 2 页");
        assertThat(session.steps().get(1).title()).isEqualTo("检索课件");
        assertThat(session.steps().get(1).detail())
                .contains("线程池").contains("2 个片段").contains("第 2 页").contains("第 4 页");
        assertThat(session.skillCalls()).isEqualTo(1);
        assertThat(session.knowledgeCalls()).isEqualTo(1);
    }

    @Test
    void shouldDescribeEmptySearchAndFailure() {
        ClassroomToolSession session = new ClassroomToolSession(1L, 1, 8, null, "English");

        session.addSearchStep("thread pool", List.of(), false);
        session.addSearchStep("thread pool", List.of(), true);

        assertThat(session.steps().get(0).detail()).contains("no matching snippets");
        assertThat(session.steps().get(1).detail()).contains("temporarily unavailable");
    }
}
