package com.sto.module.chat.dto;

import java.util.List;

public record PrepConversationDetail(
        String conversationId,
        String title,
        String topic,
        List<PrepMessageDto> messages) {
}
