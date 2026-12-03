package com.sto.module.courseware.dto;

/**
 * 课件重命名请求：只传基础名称，扩展名由后端沿用原文件。
 */
public record CoursewareRenameRequest(String name) {
}
