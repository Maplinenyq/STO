package com.sto.module.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HelpChatRequest(
        @NotBlank(message = "问题不能为空")
        @Size(max = 500, message = "问题过长，请精简后再问")
        String question) {
}
