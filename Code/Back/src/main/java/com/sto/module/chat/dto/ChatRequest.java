package com.sto.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChatRequest(
        @NotNull(message = "课程不能为空") Long courseId,
        @NotBlank(message = "会话标识不能为空") String conversationId,
        @NotBlank(message = "问题不能为空") String question) {
}
