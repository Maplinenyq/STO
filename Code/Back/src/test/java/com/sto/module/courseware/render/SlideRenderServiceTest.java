package com.sto.module.courseware.render;

import com.sto.module.courseware.entity.Courseware;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SlideRenderServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldRenderPdfPagesToPng() throws Exception {
        Path pdf = createPdf(tempDir.resolve("demo.pdf"), 2);

        SlideRenderService service = serviceWith();
        Courseware courseware = pdfCourseware();

        int pages = service.render(courseware, pdf);

        assertThat(pages).isEqualTo(2);
        assertThat(Files.exists(service.slidePath(99L, 1))).isTrue();
        assertThat(Files.exists(service.slidePath(99L, 2))).isTrue();
        assertThat(Files.size(service.slidePath(99L, 1))).isGreaterThan(0);
    }

    /** 删除：零渲染，页图只做编号左移，内容原样复用。 */
    @Test
    void shouldDeleteByRenamingImagesWithoutAnyRendering() throws Exception {
        SlideRenderService service = serviceWith();
        seedImages(service, 5);

        int count = service.renderIncremental(pdfCourseware(), tempDir.resolve("unused.pdf"),
                new SlideRenderService.IncrementalPlan(5, 4, 3, 0));

        assertThat(count).isEqualTo(4);
        assertThat(content(service, 1)).isEqualTo("old-page-1");
        assertThat(content(service, 2)).isEqualTo("old-page-2");
        assertThat(content(service, 3)).isEqualTo("old-page-4");
        assertThat(content(service, 4)).isEqualTo("old-page-5");
        assertThat(Files.exists(service.slidePath(99L, 5))).isFalse();
    }

    /** 新增：后续页右移腾位，只渲染新页这一张。 */
    @Test
    void shouldInsertByShiftingRightAndRenderingOnlyTheNewPage() throws Exception {
        SlideRenderService service = serviceWith();
        seedImages(service, 5);
        Path pdf = createPdf(tempDir.resolve("deck.pdf"), 6);

        int count = service.renderIncremental(pdfCourseware(), pdf,
                new SlideRenderService.IncrementalPlan(5, 6, 4, 4));

        assertThat(count).isEqualTo(6);
        assertThat(content(service, 1)).isEqualTo("old-page-1");
        assertThat(content(service, 3)).isEqualTo("old-page-3");
        assertThat(content(service, 5)).isEqualTo("old-page-4");
        assertThat(content(service, 6)).isEqualTo("old-page-5");
        assertThat(Files.size(service.slidePath(99L, 4))).isGreaterThan(100);
    }

    /** 编辑：页数不变、不位移，只有被改的那一页重新生成。 */
    @Test
    void shouldEditOnlyTheChangedPage() throws Exception {
        SlideRenderService service = serviceWith();
        seedImages(service, 5);
        Path pdf = createPdf(tempDir.resolve("deck.pdf"), 5);

        int count = service.renderIncremental(pdfCourseware(), pdf,
                new SlideRenderService.IncrementalPlan(5, 5, 0, 3));

        assertThat(count).isEqualTo(5);
        assertThat(content(service, 1)).isEqualTo("old-page-1");
        assertThat(content(service, 2)).isEqualTo("old-page-2");
        assertThat(content(service, 4)).isEqualTo("old-page-4");
        assertThat(content(service, 5)).isEqualTo("old-page-5");
        assertThat(Files.size(service.slidePath(99L, 3))).isGreaterThan(100);
    }

    private SlideRenderService serviceWith() {
        SlideRenderService service = new SlideRenderService();
        ReflectionTestUtils.setField(service, "storageRoot", tempDir.resolve("storage").toString());
        ReflectionTestUtils.setField(service, "dpi", 72);
        ReflectionTestUtils.setField(service, "libreOfficeEnabled", false);
        return service;
    }

    private Courseware pdfCourseware() {
        Courseware courseware = new Courseware();
        courseware.setId(99L);
        courseware.setFileType("pdf");
        return courseware;
    }

    private void seedImages(SlideRenderService service, int count) throws Exception {
        Files.createDirectories(service.slidePath(99L, 1).getParent());
        for (int i = 1; i <= count; i++) {
            Files.writeString(service.slidePath(99L, i), "old-page-" + i);
        }
    }

    private String content(SlideRenderService service, int page) throws Exception {
        return Files.readString(service.slidePath(99L, page));
    }

    private Path createPdf(Path path, int pages) throws Exception {
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i < pages; i++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 16);
                    content.newLineAtOffset(72, 700);
                    content.showText("Slide " + (i + 1));
                    content.endText();
                }
            }
            document.save(path.toFile());
        }
        return path;
    }
}
