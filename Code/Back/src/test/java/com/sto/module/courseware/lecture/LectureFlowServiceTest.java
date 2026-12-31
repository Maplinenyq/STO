package com.sto.module.courseware.lecture;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.courseware.render.SlideRenderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class LectureFlowServiceTest {

    @TempDir
    Path tempDir;

    private SlideRenderService renderService() {
        SlideRenderService service = new SlideRenderService();
        ReflectionTestUtils.setField(service, "storageRoot", tempDir.resolve("storage").toString());
        return service;
    }

    @Test
    void shouldBuildLectureFlowFromDeckNotesAndFallbackToBlocks() throws Exception {
        SlideRenderService renderService = renderService();
        Files.createDirectories(renderService.deckPath(7L).getParent());
        Files.writeString(renderService.deckPath(7L), "{\"title\":\"pinia\",\"subtitle\":\"\",\"pages\":["
                + "{\"kind\":\"cover\",\"title\":\"封面\",\"points\":[],\"blocks\":[],"
                + "\"imagePrompt\":\"\",\"note\":\"大家好，欢迎来到今天的课程。\",\"layout\":\"\"},"
                + "{\"kind\":\"concept\",\"title\":\"核心概念\",\"points\":[],\"blocks\":["
                + "{\"title\":\"状态共享\",\"detail\":\"多个组件读写同一份状态。\",\"code\":\"\",\"bullets\":[]}],"
                + "\"imagePrompt\":\"\",\"note\":\"   \",\"layout\":\"\"}]}");
        LectureFlowService service = new LectureFlowService(renderService, new ObjectMapper());

        // 还没在对话里确认开始解析时，不提前生成流程
        assertThat(service.getFlow(7L).beats()).isEmpty();
        assertThat(Files.exists(renderService.lecturePath(7L))).isFalse();
        assertThat(service.isPrepared(7L)).isFalse();

        LectureFlow flow = service.prepare(7L);

        assertThat(flow.version()).isEqualTo(LectureFlow.CURRENT_VERSION);
        assertThat(flow.coursewareId()).isEqualTo(7L);
        assertThat(flow.beats()).hasSize(2);
        LectureBeat first = flow.beats().get(0);
        assertThat(first.id()).isEqualTo("beat-1");
        assertThat(first.page()).isEqualTo(1);
        assertThat(first.title()).isEqualTo("封面");
        assertThat(first.nodes()).hasSize(2);
        assertThat(first.nodes().get(0).type()).isEqualTo(LectureNode.TYPE_SPOTLIGHT);
        assertThat(first.nodes().get(0).target()).isEqualTo("page");
        assertThat(first.nodes().get(0).targetLabel()).isEqualTo("封面");
        LectureNode firstSpeech = first.nodes().get(1);
        assertThat(firstSpeech.type()).isEqualTo(LectureNode.TYPE_SPEECH);
        assertThat(firstSpeech.text()).isEqualTo("大家好，欢迎来到今天的课程。");
        assertThat(firstSpeech.voiceStatus()).isEqualTo(LectureNode.VOICE_NONE);
        assertThat(firstSpeech.audio()).isEmpty();

        LectureBeat second = flow.beats().get(1);
        assertThat(second.nodes().get(1).text()).contains("状态共享").contains("多个组件读写同一份状态");
        assertThat(Files.exists(renderService.lecturePath(7L))).isTrue();
        assertThat(service.getFlow(7L).beats()).hasSize(2);
        assertThat(service.isPrepared(7L)).isTrue();

        service.invalidate(7L);
        assertThat(Files.exists(renderService.lecturePath(7L))).isFalse();
        assertThat(service.isPrepared(7L)).isFalse();
    }

    @Test
    void shouldFallbackToOutlineWhenDeckMissing() throws Exception {
        SlideRenderService renderService = renderService();
        Files.createDirectories(renderService.outlinePath(9L).getParent());
        Files.writeString(renderService.outlinePath(9L),
                "[{\"page\":1,\"title\":\"导入课件的标题\"}]");
        LectureFlowService service = new LectureFlowService(renderService, new ObjectMapper());

        LectureFlow flow = service.prepare(9L);

        assertThat(flow.beats()).hasSize(1);
        assertThat(service.isPrepared(9L)).isTrue();
        assertThat(flow.beats().get(0).title()).isEqualTo("导入课件的标题");
        assertThat(flow.beats().get(0).nodes().get(1).text()).contains("导入课件的标题");
    }

    @Test
    void shouldReturnEmptyFlowWhenNoDeckOrOutline() {
        LectureFlowService service = new LectureFlowService(renderService(), new ObjectMapper());

        LectureFlow flow = service.getFlow(11L);

        assertThat(flow.beats()).isEmpty();
        assertThat(flow.version()).isEqualTo(LectureFlow.CURRENT_VERSION);
        assertThat(service.isPrepared(11L)).isFalse();
        assertThat(service.prepare(11L).beats()).isEmpty();
    }
}
