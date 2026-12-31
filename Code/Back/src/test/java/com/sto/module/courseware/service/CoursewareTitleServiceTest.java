package com.sto.module.courseware.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.render.SlideRenderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class CoursewareTitleServiceTest {

    @TempDir
    Path tempDir;

    private SlideRenderService renderService() {
        SlideRenderService service = new SlideRenderService();
        ReflectionTestUtils.setField(service, "storageRoot", tempDir.resolve("storage").toString());
        return service;
    }

    @Test
    void shouldReadEnrichAndSyncAiTitle() throws Exception {
        SlideRenderService renderService = renderService();
        ObjectMapper mapper = new ObjectMapper();
        Files.createDirectories(renderService.deckPath(7L).getParent());
        Files.writeString(renderService.deckPath(7L), "{\"title\":\"pinia\",\"subtitle\":\"状态管理的艺术实践\","
                + "\"cardTitle\":\"Pinia 状态管理\",\"cardSubtitle\":\"核心概念与实战\",\"pages\":["
                + "{\"kind\":\"cover\",\"title\":\"Pinia：状态管理的艺术\"},"
                + "{\"kind\":\"concept\",\"title\":\"核心概念\"}]}");
        CoursewareTitleService service = new CoursewareTitleService(renderService, mapper);

        Courseware courseware = new Courseware();
        courseware.setId(7L);
        service.enrich(courseware);
        assertThat(courseware.getAiTitle()).isEqualTo("Pinia 状态管理");
        assertThat(courseware.getAiSubtitle()).isEqualTo("核心概念与实战");
        assertThat(service.aiTitle(999L)).isNull();
        assertThat(service.aiSubtitle(7L)).isEqualTo("核心概念与实战");

        service.syncDeckTitle(7L, "Pinia 深入浅出");
        assertThat(service.aiTitle(7L)).isEqualTo("Pinia 深入浅出");
        assertThat(service.aiSubtitle(7L)).isEqualTo("核心概念与实战");
        assertThat(Files.readString(renderService.deckPath(7L))).contains("\"title\":\"Pinia 深入浅出\"");
    }
}
