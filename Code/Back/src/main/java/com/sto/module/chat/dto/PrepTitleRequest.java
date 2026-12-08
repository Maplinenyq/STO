package com.sto.module.chat.dto;

import jakarta.validation.constraints.NotBlank;

public record PrepTitleRequest(
        @NotBlank(message = "课程主题不能为空") String topic) {
}
