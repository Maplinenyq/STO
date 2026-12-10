package com.sto.module.chat.dto;

/**
 * 把课件 / 场景绑定到备课会话，便于从「历史对话」进入时恢复右侧课件。
 */
public record PrepContextRequest(
        Long coursewareId,
        Long teacherId,
        String scene,
        String title,
        String topic) {
}
