package com.sto.module.courseware.lecture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.courseware.generate.SlideBlock;
import com.sto.module.courseware.generate.SlideDeck;
import com.sto.module.courseware.generate.SlidePage;
import com.sto.module.courseware.render.SlideRenderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 课堂流程数据：读取已解析的 lecture.json；解析动作由 {@link #prepare(Long)} 显式触发，
 * 对应学生在课堂对话里回复阿优「开始解析课件」。单页编辑/删除/新增后由生成服务调用
 * {@link #invalidate(Long)} 让流程失效，待下一次解析时按最新 deck 重建。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LectureFlowService {

    private final SlideRenderService slideRenderService;
    private final ObjectMapper objectMapper;

    /** 只读取已解析的流程；还没开始解析时返回空流程，不提前生成。 */
    public LectureFlow getFlow(Long coursewareId) {
        Path file = slideRenderService.lecturePath(coursewareId);
        if (Files.exists(file)) {
            try {
                LectureFlow saved = objectMapper.readValue(file.toFile(), LectureFlow.class);
                if (saved != null && coursewareId.equals(saved.coursewareId())) {
                    return saved;
                }
            } catch (Exception e) {
                log.warn("课件 {} 课堂流程读取失败：{}", coursewareId, e.getMessage());
            }
        }
        return new LectureFlow(coursewareId, List.of());
    }

    /**
     * 是否已经完成课堂向解析：必须真的生成了带聚光或讲稿节点的 lecture.json，
     * 仅仅页图渲染完成（READY）不算已解析。
     */
    public boolean isPrepared(Long coursewareId) {
        if (coursewareId == null) {
            return false;
        }
        LectureFlow flow = getFlow(coursewareId);
        return flow.beats().stream()
                .flatMap(beat -> beat.nodes().stream())
                .anyMatch(node -> LectureNode.TYPE_SPOTLIGHT.equals(node.type())
                        || LectureNode.TYPE_SPEECH.equals(node.type()));
    }

    /**
     * 开始解析课件：按当前 deck 的逐页 note 生成课堂流程并落盘。
     * 第一版是同步的确定性构建，后续接入讲稿改写 / 配音后可在这里扩展为异步任务。
     */
    public synchronized LectureFlow prepare(Long coursewareId) {
        Path file = slideRenderService.lecturePath(coursewareId);
        LectureFlow flow = build(coursewareId);
        save(file, flow);
        return flow;
    }

    /** 课件页集合或讲稿发生变化后，删除旧流程，下一次开始解析时按最新 deck 重新生成。 */
    public void invalidate(Long coursewareId) {
        try {
            Files.deleteIfExists(slideRenderService.lecturePath(coursewareId));
        } catch (IOException e) {
            log.warn("课件 {} 旧课堂流程清理失败：{}", coursewareId, e.getMessage());
        }
    }

    private LectureFlow build(Long coursewareId) {
        Path deckFile = slideRenderService.deckPath(coursewareId);
        if (Files.exists(deckFile)) {
            try {
                SlideDeck deck = objectMapper.readValue(deckFile.toFile(), SlideDeck.class);
                return fromDeck(coursewareId, deck);
            } catch (Exception e) {
                log.warn("课件 {} 课堂流程构建读取 deck 失败：{}", coursewareId, e.getMessage());
            }
        }
        Path outlineFile = slideRenderService.outlinePath(coursewareId);
        if (Files.exists(outlineFile)) {
            try {
                return fromOutline(coursewareId, objectMapper.readTree(outlineFile.toFile()));
            } catch (Exception e) {
                log.warn("课件 {} 课堂流程构建读取 outline 失败：{}", coursewareId, e.getMessage());
            }
        }
        return new LectureFlow(coursewareId, List.of());
    }

    private LectureFlow fromDeck(Long coursewareId, SlideDeck deck) {
        List<LectureBeat> beats = new ArrayList<>();
        int pageNo = 1;
        for (SlidePage page : deck.pages()) {
            String title = page.title().isBlank() ? "第 " + pageNo + " 页" : page.title();
            String beatId = "beat-" + pageNo;
            String speech = speechOf(page, title);
            List<LectureNode> nodes = List.of(
                    LectureNode.spotlight(beatId + "-spotlight", "page", title),
                    LectureNode.speech(beatId + "-speech", speech)
            );
            beats.add(new LectureBeat(beatId, pageNo, title, nodes));
            pageNo++;
        }
        return new LectureFlow(coursewareId, beats);
    }

    /** 导入课件没有 deck.json 时，至少按 outline.json 的页标题生成可点击的流程。 */
    private LectureFlow fromOutline(Long coursewareId, JsonNode root) {
        List<LectureBeat> beats = new ArrayList<>();
        if (root == null || !root.isArray()) {
            return new LectureFlow(coursewareId, beats);
        }
        int fallbackPage = 1;
        for (JsonNode item : root) {
            int pageNo = item.path("page").asInt(fallbackPage);
            fallbackPage = pageNo + 1;
            String title = item.path("title").asText("").trim();
            if (title.isEmpty()) {
                title = "第 " + pageNo + " 页";
            }
            String beatId = "beat-" + pageNo;
            String speech = "这一页我们来学习「" + title + "」。";
            List<LectureNode> nodes = List.of(
                    LectureNode.spotlight(beatId + "-spotlight", "page", title),
                    LectureNode.speech(beatId + "-speech", speech)
            );
            beats.add(new LectureBeat(beatId, pageNo, title, nodes));
        }
        return new LectureFlow(coursewareId, beats);
    }

    private String speechOf(SlidePage page, String title) {
        String note = oneLine(page.note());
        if (!note.isEmpty()) {
            return note;
        }
        List<String> parts = new ArrayList<>();
        for (SlideBlock block : page.blocks()) {
            String blockTitle = oneLine(block.title());
            String detail = oneLine(block.detail());
            if (detail.isEmpty() && !block.bullets().isEmpty()) {
                detail = String.join("，", block.bullets());
            }
            if (blockTitle.isEmpty()) {
                if (!detail.isEmpty()) {
                    parts.add(detail);
                }
            } else if (detail.isEmpty()) {
                parts.add(blockTitle);
            } else {
                parts.add(blockTitle + "：" + detail);
            }
        }
        if (!parts.isEmpty()) {
            return trimTo(String.join("；", parts), 400);
        }
        if (!page.points().isEmpty()) {
            return trimTo(String.join("；", page.points()), 400);
        }
        return "这一页我们来学习「" + title + "」。";
    }

    private String oneLine(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    private String trimTo(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    private void save(Path file, LectureFlow flow) {
        try {
            Files.createDirectories(file.getParent());
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), flow);
        } catch (IOException e) {
            log.warn("课堂流程落盘失败：{}", e.getMessage());
        }
    }
}
