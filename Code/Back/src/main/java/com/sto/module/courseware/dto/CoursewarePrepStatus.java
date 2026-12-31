package com.sto.module.courseware.dto;

/**
 * 课件预览弹窗的状态：是否已经解析完成，以及当前用户可恢复的所属课堂会话。
 */
public record CoursewarePrepStatus(Long coursewareId, boolean parsed, String conversationId) {
}
