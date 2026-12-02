package com.sto.module.courseware.parse;

import org.apache.poi.sl.usermodel.Placeholder;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextShape;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class PptxDocumentParser implements DocumentParser {

    @Override
    public boolean supports(String extension) {
        return "pptx".equalsIgnoreCase(extension);
    }

    @Override
    public List<ParsedPage> parse(Path file) throws IOException {
        List<ParsedPage> pages = new ArrayList<>();
        try (InputStream in = Files.newInputStream(file);
             XMLSlideShow slideShow = new XMLSlideShow(in)) {
            int pageNo = 1;
            for (XSLFSlide slide : slideShow.getSlides()) {
                String title = "";
                StringBuilder text = new StringBuilder();
                for (XSLFShape shape : slide.getShapes()) {
                    String value = extractText(shape);
                    if (value.isEmpty()) {
                        continue;
                    }
                    if (title.isEmpty() && shape instanceof XSLFTextShape textShape
                            && textShape.getTextType() == Placeholder.TITLE) {
                        title = value;
                    }
                    text.append(value).append('\n');
                }
                pages.add(new ParsedPage(pageNo++, title, text.toString().trim()));
            }
        }
        return pages;
    }

    private String extractText(XSLFShape shape) {
        if (!(shape instanceof XSLFTextShape textShape)) {
            return "";
        }
        String text = textShape.getText();
        return text == null ? "" : text.trim();
    }
}
