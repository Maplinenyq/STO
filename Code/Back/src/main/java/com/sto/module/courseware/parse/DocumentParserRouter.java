package com.sto.module.courseware.parse;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DocumentParserRouter {

    private final List<DocumentParser> parsers;

    public List<ParsedPage> parse(Path file) throws IOException {
        String extension = StringUtils.getFilenameExtension(file.getFileName().toString());
        return parsers.stream()
                .filter(parser -> parser.supports(extension))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED))
                .parse(file);
    }
}
