package com.sto.module.courseware.dto;

/**
 * 编辑文件夹请求：name 与 pinned 都可为空，只更新传入的字段。
 */
public record CoursewareFolderUpdateRequest(String name, Boolean pinned) {
}
