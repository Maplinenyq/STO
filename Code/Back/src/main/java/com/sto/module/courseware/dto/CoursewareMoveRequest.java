package com.sto.module.courseware.dto;

/**
 * 课件移动请求：folderId 为 null 表示移动到根目录。
 */
public record CoursewareMoveRequest(Long folderId) {
}
