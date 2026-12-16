package com.sto.module.courseware.dto;

/**
 * AI 生成课件的入参：topic 为课程主题，conversationId 用于回溯学生学习背景。
 */
public record CoursewareGenerateRequest(String conversationId, String topic, String title) {
}
