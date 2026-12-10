package com.sto.module.chat.dto;

/**
 * 备课历史会话摘要，updatedAt 为毫秒时间戳，前端按年月日分组。
 */
public record PrepConversationDto(
        String conversationId,
        String title,
        String topic,
        long updatedAt) {
}
