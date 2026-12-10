package com.sto.module.chat.dto;

import java.util.List;

public record PrepConversationDetail(
        String conversationId,
        String title,
        String topic,
        Long coursewareId,
        Long teacherId,
        String scene,
        List<PrepMessageDto> messages) {
}
