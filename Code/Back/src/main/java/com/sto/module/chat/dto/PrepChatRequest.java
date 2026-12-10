package com.sto.module.chat.dto;

import jakarta.validation.constraints.NotBlank;

public record PrepChatRequest(
        @NotBlank(message = "会话标识不能为空") String conversationId,
        @NotBlank(message = "课程主题不能为空") String topic,
        @NotBlank(message = "问题不能为空") String question,
        String title,
        String coursewareName,
        Long courseId,
        Integer pageNo,
        Integer totalPages,
        Long coursewareId,
        String scene,
        String teacherOptions) {
}
