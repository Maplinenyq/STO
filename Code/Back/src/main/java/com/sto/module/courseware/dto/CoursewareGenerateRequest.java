package com.sto.module.courseware.dto;

/**
 * AI 生成课件的入参：topic 为课程主题，conversationId 用于回溯学生学习背景；
 * preferDark 为当前用户选择的明暗主题（true 深色 / false 浅色 / null 未指定）。
 */
public record CoursewareGenerateRequest(String conversationId, String topic, String title, Boolean preferDark) {

    public CoursewareGenerateRequest(String conversationId, String topic, String title) {
        this(conversationId, topic, title, null);
    }
}
