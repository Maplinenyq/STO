package com.sto.module.chat.tool;

import com.sto.module.chat.dto.ThinkingStep;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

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
    private final String language;
    private final List<ThinkingStep> steps = new CopyOnWriteArrayList<>();
    private final AtomicInteger stepSeq = new AtomicInteger();

    public ClassroomToolSession(Long courseId, Integer pageNo, Integer totalPages,
                                BiConsumer<String, Map<String, Object>> events) {
        this(courseId, pageNo, totalPages, events, "中文");
    }

    public ClassroomToolSession(Long courseId, Integer pageNo, Integer totalPages,
                                BiConsumer<String, Map<String, Object>> events, String language) {
        this.courseId = courseId;
        this.totalPages = totalPages == null || totalPages < 1 ? 999 : totalPages;
        int start = pageNo == null || pageNo < 1 ? 1 : pageNo;
        this.page = new AtomicInteger(Math.min(start, this.totalPages));
        this.events = events == null ? (event, payload) -> { } : events;
        this.language = language == null ? "中文" : language;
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

    public List<ThinkingStep> steps() {
        return List.copyOf(steps);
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
        addStep(text("翻到第 " + next + " 页", "Turn to page " + next, next + " ページへ移動"),
                text("把课件展示切换到第 " + next + " 页，继续围绕当前页讲解",
                        "Move the courseware view to page " + next + " and continue explaining from there",
                        "教材表示を " + next + " ページに切り替え、そのページをもとに説明を続けます"));
        return "已为您翻到第 " + next + " 页";
    }

    public void recordKnowledge() {
        knowledgeCalls.incrementAndGet();
    }

    /**
     * 记录检索课件的结果，作为思考过程里的真实步骤。
     * pages 为命中的页码（可重复），failed 表示检索服务异常。
     */
    public void addSearchStep(String query, List<Integer> pages, boolean failed) {
        String keyword = query == null ? "" : query.replaceAll("\\s+", " ").trim();
        if (keyword.length() > 50) {
            keyword = keyword.substring(0, 50) + "…";
        }
        Set<Integer> unique = new LinkedHashSet<>();
        if (pages != null) {
            for (Integer pageNo : pages) {
                if (pageNo != null) {
                    unique.add(pageNo);
                }
            }
        }
        String title = text("检索课件", "Search courseware", "教材を検索");
        String detail;
        if (failed) {
            detail = text("检索「" + keyword + "」时服务暂不可用",
                    "Search for “" + keyword + "” was temporarily unavailable",
                    "「" + keyword + "」の検索は一時的に利用できませんでした");
        } else if (unique.isEmpty()) {
            detail = text("检索「" + keyword + "」，当前课件中没有匹配片段",
                    "Searched “" + keyword + "”: no matching snippets in the courseware",
                    "「" + keyword + "」を検索しましたが、教材に一致する箇所はありませんでした");
        } else {
            String zhPages = unique.stream().map(p -> "第 " + p + " 页").collect(Collectors.joining("、"));
            String enPages = "page" + (unique.size() > 1 ? "s " : " ") + unique.stream()
                    .map(String::valueOf).collect(Collectors.joining(", "));
            String jaPages = unique.stream().map(p -> p + " ページ").collect(Collectors.joining("、"));
            detail = text("检索「" + keyword + "」，命中 " + unique.size() + " 个片段（" + zhPages + "）",
                    "Searched “" + keyword + "”: " + unique.size() + " matching snippet"
                            + (unique.size() > 1 ? "s" : "") + " (" + enPages + ")",
                    "「" + keyword + "」を検索：" + unique.size() + " 件の一致（" + jaPages + "）");
        }
        addStep(title, detail);
    }

    private void addStep(String title, String detail) {
        ThinkingStep step = new ThinkingStep("step-" + stepSeq.incrementAndGet(), title, detail, "done");
        steps.add(step);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", step.id());
        payload.put("title", step.title());
        payload.put("detail", step.detail());
        payload.put("status", step.status());
        events.accept("step", payload);
    }

    private String text(String zh, String en, String ja) {
        if ("English".equals(language)) {
            return en;
        }
        if ("日本語".equals(language)) {
            return ja;
        }
        return zh;
    }

    public Map<String, Object> toToolContext() {
        Map<String, Object> context = new HashMap<>();
        context.put(CONTEXT_KEY, this);
        return context;
    }
}
