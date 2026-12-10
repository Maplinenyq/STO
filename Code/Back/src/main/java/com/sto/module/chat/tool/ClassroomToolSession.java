package com.sto.module.chat.tool;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * 单次备课对话内的工具调用会话：记录当前页码、技能 / 知识库调用次数，
 * 并在翻页时把新页码实时推给前端。
 */
public class ClassroomToolSession {

    public static final String CONTEXT_KEY = "classroomToolSession";

    private final Long courseId;
    private final int totalPages;
    private final AtomicInteger page;
    private final AtomicInteger skillCalls = new AtomicInteger();
    private final AtomicInteger knowledgeCalls = new AtomicInteger();
    private final BiConsumer<String, Map<String, Object>> events;

    public ClassroomToolSession(Long courseId, Integer pageNo, Integer totalPages,
                                BiConsumer<String, Map<String, Object>> events) {
        this.courseId = courseId;
        this.totalPages = totalPages == null || totalPages < 1 ? 999 : totalPages;
        int start = pageNo == null || pageNo < 1 ? 1 : pageNo;
        this.page = new AtomicInteger(Math.min(start, this.totalPages));
        this.events = events == null ? (event, payload) -> { } : events;
    }

    public Long courseId() {
        return courseId;
    }

    public int skillCalls() {
        return skillCalls.get();
    }

    public int knowledgeCalls() {
        return knowledgeCalls.get();
    }

    /**
     * 按方向翻页，返回给模型的执行结果；同时把新页码以 page 事件推给前端。
     */
    public String turnPage(int delta) {
        skillCalls.incrementAndGet();
        int current = page.get();
        int next = Math.min(Math.max(1, current + delta), totalPages);
        if (next == current) {
            return delta > 0
                    ? "已经是最后一页了（第 " + current + " 页）"
                    : "已经是第一页了";
        }
        page.set(next);
        events.accept("page", Map.of("page", next));
        return "已为您翻到第 " + next + " 页";
    }

    public void recordKnowledge() {
        knowledgeCalls.incrementAndGet();
    }

    public Map<String, Object> toToolContext() {
        Map<String, Object> context = new HashMap<>();
        context.put(CONTEXT_KEY, this);
        return context;
    }
}
