package com.sto.module.courseware.dto;

/**
 * 新建文件夹请求。
 */
public record CoursewareFolderRequest(Long courseId, Long parentId, String name) {
}
