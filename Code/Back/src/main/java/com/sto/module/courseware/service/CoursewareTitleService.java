package com.sto.module.courseware.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.render.SlideRenderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 课件展示标题：AI 生成课件在 deck.json 的封面页 title 里有模型总结的课程标题
 * （顶层 title 常是用户输入的短标题），列表/卡片优先展示封面标题（前端统一包成《...》）；
 * 导入课件没有 deck.json 时返回 null，回退文件名。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoursewareTitleService {

    /** deck.json 里用于展示的标题信息：优先取卡片专用短标题，旧数据回退封面标题与 subtitle。 */
    public record DeckMeta(String title, String subtitle) {
    }

    private final SlideRenderService slideRenderService;
    private final ObjectMapper objectMapper;

    /** 读取 deck.json 的展示标题与副标题；没有或读取失败返回 null。 */
    public DeckMeta read(Long coursewareId) {
        if (coursewareId == null) {
            return null;
        }
        Path file = slideRenderService.deckPath(coursewareId);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(file.toFile());
            String title = "";
            JsonNode pages = node.path("pages");
            if (pages.isArray()) {
                for (JsonNode page : pages) {
                    if ("cover".equals(page.path("kind").asText())) {
                        String coverTitle = page.path("title").asText("").trim();
                        if (!coverTitle.isEmpty()) {
                            title = coverTitle;
                        }
                        break;
                    }
                }
            }
            if (title.isEmpty()) {
                title = node.path("title").asText("").trim();
            }
            String subtitle = node.path("subtitle").asText("").trim();
            String cardTitle = node.path("cardTitle").asText("").trim();
            String cardSubtitle = node.path("cardSubtitle").asText("").trim();
            String displayTitle = cardTitle.isEmpty() ? title : cardTitle;
            String displaySubtitle = cardSubtitle.isEmpty() ? subtitle : cardSubtitle;
            return new DeckMeta(displayTitle.isEmpty() ? null : displayTitle,
                    displaySubtitle.isEmpty() ? null : displaySubtitle);
        } catch (Exception e) {
            log.debug("读取课件 {} AI 标题失败: {}", coursewareId, e.getMessage());
            return null;
        }
    }

    /** 读取 deck.json 的展示标题；不存在或读取失败返回 null。 */
    public String aiTitle(Long coursewareId) {
        DeckMeta meta = read(coursewareId);
        return meta == null ? null : meta.title();
    }

    /** 读取 deck.json 的展示副标题；不存在或读取失败返回 null。 */
    public String aiSubtitle(Long coursewareId) {
        DeckMeta meta = read(coursewareId);
        return meta == null ? null : meta.subtitle();
    }

    public void enrich(Courseware courseware) {
        if (courseware != null && courseware.getId() != null) {
            DeckMeta meta = read(courseware.getId());
            if (meta != null) {
                courseware.setAiTitle(meta.title());
                courseware.setAiSubtitle(meta.subtitle());
            }
        }
    }

    public void enrich(List<Courseware> coursewares) {
        if (coursewares == null || coursewares.isEmpty()) {
            return;
        }
        for (Courseware courseware : coursewares) {
            enrich(courseware);
        }
    }

    /** 用户主动重命名课件时同步 deck.json 的 title，让卡片展示标题跟文件名保持一致。 */
    public void syncDeckTitle(Long coursewareId, String title) {
        if (coursewareId == null || title == null || title.isBlank()) {
            return;
        }
        Path file = slideRenderService.deckPath(coursewareId);
        if (!Files.exists(file)) {
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(file.toFile());
            if (root instanceof ObjectNode node) {
                node.put("title", title);
                node.put("cardTitle", title);
                JsonNode pages = node.path("pages");
                if (pages.isArray()) {
                    for (JsonNode page : pages) {
                        if ("cover".equals(page.path("kind").asText()) && page instanceof ObjectNode cover) {
                            cover.put("title", title);
                            break;
                        }
                    }
                }
                objectMapper.writeValue(file.toFile(), node);
            }
        } catch (Exception e) {
            log.warn("同步课件 {} 的 AI 标题失败: {}", coursewareId, e.getMessage());
        }
    }
}
