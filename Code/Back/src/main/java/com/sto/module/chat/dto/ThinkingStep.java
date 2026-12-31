package com.sto.module.chat.dto;

/**
 * 一条助手消息的处理步骤：只记录系统真实执行的检索、翻页、生成等动作，
 * 由前端在「技能调用 / 工具调用 / 耗时」后面的展开按钮中展示。
 */
public record ThinkingStep(String id, String title, String detail, String status) {

    public ThinkingStep {
        id = id == null ? "" : id.trim();
        title = title == null ? "" : title.trim();
        detail = detail == null ? "" : detail.trim();
        status = status == null || status.isBlank() ? "done" : status.trim();
    }
}
