package com.sto.module.courseware.mq;

import java.io.Serializable;

public record CoursewareParseMessage(Long coursewareId, String relativePath, String fileType)
        implements Serializable {
}
