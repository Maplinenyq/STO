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
        Path pdf = tempDir.resolve("demo.pdf");
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i < 2; i++) {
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
            document.save(pdf.toFile());
        }

        SlideRenderService service = new SlideRenderService();
        ReflectionTestUtils.setField(service, "storageRoot", tempDir.resolve("storage").toString());
        ReflectionTestUtils.setField(service, "dpi", 72);
        ReflectionTestUtils.setField(service, "libreOfficeEnabled", false);

        Courseware courseware = new Courseware();
        courseware.setId(99L);
        courseware.setFileType("pdf");

        int pages = service.render(courseware, pdf);

        assertThat(pages).isEqualTo(2);
        assertThat(Files.exists(service.slidePath(99L, 1))).isTrue();
        assertThat(Files.exists(service.slidePath(99L, 2))).isTrue();
        assertThat(Files.size(service.slidePath(99L, 1))).isGreaterThan(0);
    }
}
