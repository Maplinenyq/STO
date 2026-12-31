package com.sto.module.chat.dto;

import java.util.List;

public record PrepMessageDto(
        String role,
        String content,
        long createdAt,
        List<String> suggestions,
        int skills,
        int knowledge,
        int durationSeconds,
        List<ThinkingStep> steps) {
}
