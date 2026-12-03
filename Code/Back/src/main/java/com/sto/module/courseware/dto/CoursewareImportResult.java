package com.sto.module.courseware.dto;

import java.util.List;

/**
 * 课件批量导入结果。
 */
public record CoursewareImportResult(int imported, int skipped, List<String> messages) {
}
