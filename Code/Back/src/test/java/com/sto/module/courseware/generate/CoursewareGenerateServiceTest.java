package com.sto.module.courseware.generate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.chat.dto.PrepConversationDetail;
import com.sto.module.chat.service.PrepConversationService;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.lecture.LectureFlowService;
import com.sto.module.courseware.mq.CoursewareParseProducer;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareFavoriteService;
import com.sto.module.courseware.service.CoursewareSearchService;
import com.sto.module.courseware.service.CoursewareService;
import com.sto.module.courseware.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CoursewareGenerateServiceTest {

    @TempDir
    Path tempDir;

    private CoursewareGenerateService service(SlideRenderService renderService,
                                               CoursewareService coursewareService,
                                               PrepConversationService prepService) {
        CoursewareGenerateService service = new CoursewareGenerateService(
                mock(SlideOutlineService.class), mock(PptxSlideWriter.class), mock(WanxImageService.class),
                renderService, new ObjectMapper(), coursewareService, mock(FileStorageService.class),
                mock(CoursewareSearchService.class), mock(CoursewareFavoriteService.class),
                mock(CoursewareParseProducer.class), prepService, mock(LectureFlowService.class));
        ReflectionTestUtils.setField(service, "courseId", 1L);
        return service;
    }

    private SlideRenderService renderService() {
        SlideRenderService service = new SlideRenderService();
        ReflectionTestUtils.setField(service, "storageRoot", tempDir.toString());
        return service;
    }

    private Courseware courseware(long id) {
        Courseware courseware = new Courseware();
        courseware.setId(id);
        courseware.setCourseId(1L);
        courseware.setFileType("pptx");
        return courseware;
    }

    private PrepConversationDetail detail(String conversationId, long coursewareId) {
        return new PrepConversationDetail(conversationId, "t", "t", coursewareId, null, null, List.of());
    }

    @Test
    void shouldReuseOnlyCoursewareOwnedByCurrentConversation() throws Exception {
        SlideRenderService renderService = renderService();
        Files.createDirectories(renderService.deckPath(92L).getParent());
        Files.writeString(renderService.deckPath(92L), "{}");
        Courseware courseware = courseware(92L);
        CoursewareService coursewareService = mock(CoursewareService.class);
        when(coursewareService.getById(92L)).thenReturn(courseware);
        PrepConversationService prepService = mock(PrepConversationService.class);
        when(prepService.detail("conv-a", 1L)).thenReturn(detail("conv-a", 92L));
        when(prepService.detail("conv-b", 1L)).thenReturn(detail("conv-b", 92L));
        when(prepService.isOwner("conv-a", 92L)).thenReturn(true);
        when(prepService.isOwner("conv-b", 92L)).thenReturn(false);
        CoursewareGenerateService service = service(renderService, coursewareService, prepService);

        Courseware own = ReflectionTestUtils.invokeMethod(service, "findReusableCourseware", 1L, "conv-a");
        Courseware other = ReflectionTestUtils.invokeMethod(service, "findReusableCourseware", 1L, "conv-b");

        assertThat(own).isSameAs(courseware);
        assertThat(other).isNull();
    }

    @Test
    void shouldNotOverwriteImportedCoursewareWithoutDeck() {
        SlideRenderService renderService = renderService();
        Courseware courseware = courseware(93L);
        CoursewareService coursewareService = mock(CoursewareService.class);
        when(coursewareService.getById(93L)).thenReturn(courseware);
        PrepConversationService prepService = mock(PrepConversationService.class);
        when(prepService.detail("conv-a", 1L)).thenReturn(detail("conv-a", 93L));
        when(prepService.isOwner("conv-a", 93L)).thenReturn(true);
        CoursewareGenerateService service = service(renderService, coursewareService, prepService);

        Courseware reusable = ReflectionTestUtils.invokeMethod(service, "findReusableCourseware", 1L, "conv-a");

        assertThat(reusable).isNull();
    }
}
