package com.sto.module.courseware.dto;

import com.sto.module.courseware.document.CoursewareSearchDoc;

import java.util.List;

/**
 * 课件搜索结果：当前页记录 + 命中总数。
 */
public record CoursewareSearchResult(List<CoursewareSearchDoc> records, long total) {
}
