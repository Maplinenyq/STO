package com.sto.module.courseware.parse;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface DocumentParser {

    boolean supports(String extension);

    List<ParsedPage> parse(Path file) throws IOException;
}
