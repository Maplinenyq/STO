package com.sto.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PrepRenameRequest(
        @NotBlank(message = "标题不能为空")
        @Size(max = 40, message = "标题不能超过 40 个字")
        String title) {
}
