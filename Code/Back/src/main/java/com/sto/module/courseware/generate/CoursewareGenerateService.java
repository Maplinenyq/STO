package com.sto.module.courseware.generate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.chat.dto.PrepConversationDetail;
import com.sto.module.chat.service.PrepConversationService;
import com.sto.module.courseware.dto.CoursewareGenerateRequest;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareStatus;
import com.sto.module.courseware.lecture.LectureFlowService;
import com.sto.module.courseware.mq.CoursewareParseMessage;
import com.sto.module.courseware.mq.CoursewareParseProducer;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareFavoriteService;
import com.sto.module.courseware.service.CoursewareSearchService;
import com.sto.module.courseware.service.CoursewareService;
import com.sto.module.courseware.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * AI 生成课件：大纲 → pptx → 落盘 → 建课件记录 → 交给既有解析管线渲染页图。
 *
 * 一个备课对话只操作一个课件：会话已绑定课件时重新生成会原地覆盖该课件
 * （同一 id、新文件），未绑定时才新建并绑定。生成结果挂在公共课程下
 * （所有课堂可见），同时自动加入创建者收藏（我的课堂可见）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoursewareGenerateService {

    private static final int PROFILE_LIMIT = 20;

    private final SlideOutlineService outlineService;
    private final PptxSlideWriter slideWriter;
    private final WanxImageService imageService;
    private final SlideRenderService slideRenderService;
    private final ObjectMapper objectMapper;
    private final CoursewareService coursewareService;
    private final FileStorageService storageService;
    private final CoursewareSearchService searchService;
    private final CoursewareFavoriteService favoriteService;
    private final CoursewareParseProducer producer;
    private final PrepConversationService prepConversationService;
    private final LectureFlowService lectureFlowService;

    @Value("${sto.courseware.default-import-course-id:1}")
    private Long courseId;

    @Value("${sto.storage.root:./data/uploads}")
    private String storageRoot;

    /** 万相限流约 2 QPS：固定 2 并发 + 任务创建 429 重试，保证配图成功率。 */
    private final ExecutorService imagePool = Executors.newFixedThreadPool(2, r -> {
        Thread thread = new Thread(r, "wanx-image");
        thread.setDaemon(true);
        return thread;
    });

    public Courseware generate(Long userId, CoursewareGenerateRequest request) {
        String topic = request == null || request.topic() == null ? "" : request.topic().trim();
        String title = request == null || request.title() == null ? "" : request.title().trim();
        if (topic.isBlank() && title.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少课程主题");
        }
        String subject = topic.isBlank() ? title : topic;
        String deckTitle = title.isBlank() ? subject : title;

        String profile = collectProfile(request == null ? null : request.conversationId());
        SlideDeck deck = outlineService.generate(subject, deckTitle, profile);
        Map<Integer, byte[]> images = generateImages(deck);
        // 跟随当前用户选择的明暗主题：前端传 true 深色 / false 浅色
        Boolean preferDark = request == null ? null : request.preferDark();

        Courseware courseware = findReusableCourseware(userId,
                request == null ? null : request.conversationId());
        boolean reuse = courseware != null;
        Path base = Paths.get(storageRoot, "generate-tmp");
        Path tempFile = base.resolve(UUID.randomUUID().toString().replace("-", "") + ".pptx");
        try {
            PptxSlideWriter.LayoutPlan plan = slideWriter.write(deck, images, tempFile, null, preferDark);
            long size = Files.size(tempFile);
            if (reuse) {
                updateExisting(courseware, tempFile, size);
                log.info("AI 课件原地更新：id={}，{} 页，{} KB", courseware.getId(), deck.pageCount(), size / 1024);
            } else {
                courseware = createNew(deckTitle, tempFile, size);
                favoriteService.add(userId, courseware.getId(), null);
                if (request != null && request.conversationId() != null && !request.conversationId().isBlank()) {
                    // 新生成的课件绑定到会话：之后编辑/重新生成都在这份课件上进行
                    prepConversationService.bindContext(request.conversationId(), userId,
                            courseware.getId(), null, null, deckTitle, topic);
                }
                log.info("AI 课件生成完成：id={}，{} 页，{} KB",
                        courseware.getId(), deck.pageCount(), size / 1024);
            }
            saveDeck(courseware.getId(), deck, images, plan);
            return courseware;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "课件生成失败", e);
        } finally {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // 临时文件清理失败不影响主流程
            }
        }
    }

    /** 并发生成页面配图（cover/section 的 imagePrompt），单张失败直接降级为无图，不阻塞主流程。 */
    private Map<Integer, byte[]> generateImages(SlideDeck deck) {
        Map<Integer, CompletableFuture<byte[]>> futures = new HashMap<>();
        for (int i = 0; i < deck.pages().size(); i++) {
            SlidePage page = deck.pages().get(i);
            if (page.imagePrompt() != null && !page.imagePrompt().isBlank()) {
                int index = i;
                futures.put(index, CompletableFuture.supplyAsync(() -> imageService.generate(page.imagePrompt()), imagePool));
            }
        }
        Map<Integer, byte[]> images = new HashMap<>();
        if (futures.isEmpty()) {
            return images;
        }
        CompletableFuture<?>[] all = futures.values().toArray(new CompletableFuture[0]);
        try {
            CompletableFuture.allOf(all).get(110, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("课件配图部分超时，忽略未完成的: {}", e.getMessage());
        }
        futures.forEach((index, future) -> {
            try {
                byte[] image = future.getNow(null);
                if (image != null && image.length > 0) {
                    images.put(index, image);
                }
            } catch (Exception ignored) {
                // 单张图失败不影响整体
            }
        });
        log.info("课件配图完成 {}/{} 张", images.size(), futures.size());
        return images;
    }

    /** 会话已绑定课件时复用该课件（原地覆盖），否则返回 null 走新建。 */
    private Courseware findReusableCourseware(Long userId, String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            return null;
        }
        try {
            PrepConversationDetail detail = prepConversationService.detail(conversationId, userId);
            if (detail == null || detail.coursewareId() == null) {
                return null;
            }
            Courseware courseware = coursewareService.getById(detail.coursewareId());
            if (courseware == null) {
                return null;
            }
            // 只覆盖本会话独占的 AI 生成课件：
            // 1) 课件必须有自己的语义大纲（导入课件没有 deck.json，不能被重新生成覆盖）
            // 2) 课件必须归本会话所有，其他会话（含历史遗留的共用绑定）一律新建一份，避免互相覆盖
            if (!isGeneratedInConversation(courseware)
                    || !Files.exists(slideRenderService.deckPath(courseware.getId()))
                    || !prepConversationService.isOwner(conversationId, courseware.getId())) {
                return null;
            }
            return courseware;
        } catch (Exception e) {
            log.warn("查询会话绑定课件失败: {}", e.getMessage());
            return null;
        }
    }

    /** AI 生成的课件都挂在默认课程下且由生成入口写入；文件名与课件标题一致。这里用 course + 关键特征判断。 */
    private boolean isGeneratedInConversation(Courseware courseware) {
        return courseId.equals(courseware.getCourseId())
                && "pptx".equalsIgnoreCase(courseware.getFileType());
    }

    /**
     * 落盘语义大纲、每页标题与配图：
     * 讲稿栏读 outline.json 显示真实页标题，单页编辑/删除则读 deck.json 重建整份 pptx。
     */
    private void saveDeck(Long coursewareId, SlideDeck deck, Map<Integer, byte[]> images,
                          PptxSlideWriter.LayoutPlan plan) {
        try {
            // 页集合或讲者备注变化后，旧课堂流程与音频缓存都需要重新生成
            lectureFlowService.invalidate(coursewareId);
            Path outline = slideRenderService.outlinePath(coursewareId);
            Files.createDirectories(outline.getParent());
            objectMapper.writeValue(slideRenderService.deckPath(coursewareId).toFile(), deck);
            if (plan != null) {
                objectMapper.writeValue(slideRenderService.layoutPath(coursewareId).toFile(), plan);
            }
            List<Map<String, Object>> pages = new ArrayList<>(deck.pages().size());
            for (int i = 0; i < deck.pages().size(); i++) {
                pages.add(Map.of("page", i + 1, "title", deck.pages().get(i).title()));
            }
            objectMapper.writeValue(outline.toFile(), pages);
            Path imgDir = slideRenderService.imageDir(coursewareId);
            Files.createDirectories(imgDir);
            for (Map.Entry<Integer, byte[]> entry : images.entrySet()) {
                byte[] data = entry.getValue();
                if (data != null && data.length > 0) {
                    Files.write(imgDir.resolve("img-" + (entry.getKey() + 1) + ".png"), data);
                }
            }
        } catch (Exception e) {
            log.warn("课件 {} 大纲落盘失败: {}", coursewareId, e.getMessage());
        }
    }

    /** 读取生成时保存的语义大纲；导入类课件没有这份数据，不支持单页编辑。 */
    private SlideDeck loadDeck(Long coursewareId) {
        Path file = slideRenderService.deckPath(coursewareId);
        if (!Files.exists(file)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "这份课件是导入的，暂不支持单页编辑，先让 AI 重新生成一次即可");
        }
        try {
            return objectMapper.readValue(file.toFile(), SlideDeck.class);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "课件结构读取失败", e);
        }
    }

    private Map<Integer, byte[]> loadImages(Long coursewareId, int count) {
        Map<Integer, byte[]> images = new HashMap<>();
        Path dir = slideRenderService.imageDir(coursewareId);
        for (int i = 0; i < count; i++) {
            Path path = dir.resolve("img-" + (i + 1) + ".png");
            if (!Files.exists(path)) {
                continue;
            }
            try {
                images.put(i, Files.readAllBytes(path));
            } catch (IOException e) {
                log.warn("课件 {} 第 {} 页配图读取失败", coursewareId, i + 1);
            }
        }
        return images;
    }

    /** 按新的页集合重写整份 pptx，覆盖原文件并按增量计划重渲染页图。 */
    private void rewriteDeck(Courseware courseware, SlideDeck deck, Map<Integer, byte[]> images,
                             PptxSlideWriter.LayoutPlan plan,
                             SlideRenderService.IncrementalPlan incremental) throws IOException {
        Path tempFile = Paths.get(storageRoot, "generate-tmp",
                UUID.randomUUID().toString().replace("-", "") + ".pptx");
        PptxSlideWriter.LayoutPlan next = slideWriter.write(deck, images, tempFile, plan);
        long size = Files.size(tempFile);
        // 页图按增量计划重渲染；解析与索引在 rewriteAndRender 末尾异步补回
        rewriteAndRender(courseware, tempFile, size, incremental);
        saveDeck(courseware.getId(), deck, images, next);
    }

    /** 覆盖课件文件并按增量计划重渲染页图，随后异步投递 MQ 消息补回解析与索引。 */
    private void rewriteAndRender(Courseware courseware, Path tempFile, long size,
                                  SlideRenderService.IncrementalPlan incremental) throws IOException {
        String oldPath = courseware.getFilePath();
        String newPath = storageService.saveFile(courseId, tempFile);
        Courseware pending = new Courseware();
        pending.setId(courseware.getId());
        pending.setFilePath(newPath);
        pending.setFileSize(size);
        pending.setStatus(CoursewareStatus.PENDING);
        coursewareService.updateById(pending);
        if (oldPath != null && !oldPath.equals(newPath)) {
            storageService.delete(oldPath);
        }
        int pages;
        if (incremental != null) {
            try {
                pages = slideRenderService.renderIncremental(courseware, tempFile, incremental);
            } catch (Exception e) {
                // 位移到一半失败时，全量渲染会先清空页图再按新 PDF 重建，自动恢复一致
                log.warn("课件 {} 增量渲染失败，退回全量渲染：{}", courseware.getId(), e.getMessage());
                pages = slideRenderService.render(courseware, tempFile);
            }
        } else {
            pages = slideRenderService.render(courseware, tempFile);
        }
        Courseware ready = new Courseware();
        ready.setId(courseware.getId());
        ready.setStatus(pages > 0 ? CoursewareStatus.READY : CoursewareStatus.FAILED);
        ready.setSlideCount(pages);
        coursewareService.updateById(ready);
        if (pages > 0) {
            // 页图与状态已就绪，异步补回文本解析、分块、向量化与 Mongo/ES 索引；
            // 消费端不改状态、不重渲染页图，因此不影响 HTTP 响应与前端就绪判断
            producer.sendReindex(courseware.getId(), newPath, "pptx");
        }
        log.info("课件 {} 单页改动：{}完成后共 {} 页，已投递索引重建消息",
                courseware.getId(), incremental != null ? "增量渲染" : "全量渲染", pages);
    }

    /** 读取生成时保存的排版方案（配色主题 + 每页变体）；老课件可能没有。 */
    private PptxSlideWriter.LayoutPlan loadPlan(Long coursewareId) {
        Path file = slideRenderService.layoutPath(coursewareId);
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return objectMapper.readValue(file.toFile(), PptxSlideWriter.LayoutPlan.class);
        } catch (IOException e) {
            log.warn("课件 {} 排版方案读取失败: {}", coursewareId, e.getMessage());
            return null;
        }
    }

    /** 保留主题与其它页排版，只让指定页重新随机（-1 表示重新抽）。 */
    private PptxSlideWriter.LayoutPlan resetVariant(PptxSlideWriter.LayoutPlan plan, int index, int pageCount) {
        if (plan == null || plan.variants() == null || plan.variants().size() != pageCount) {
            return plan;
        }
        List<Integer> variants = new ArrayList<>(plan.variants());
        if (index >= 0 && index < variants.size()) {
            variants.set(index, -1);
        }
        return new PptxSlideWriter.LayoutPlan(plan.theme(), plan.bg(), variants);
    }

    /** 插入一页时补一个 -1 让新页重新抽版式，后续页沿用各自原版式。 */
    private PptxSlideWriter.LayoutPlan insertVariant(PptxSlideWriter.LayoutPlan plan, int index, int oldPageCount) {
        if (plan == null || plan.variants() == null || plan.variants().size() != oldPageCount) {
            return plan;
        }
        List<Integer> variants = new ArrayList<>(plan.variants());
        variants.add(Math.min(Math.max(index, 0), variants.size()), -1);
        return new PptxSlideWriter.LayoutPlan(plan.theme(), plan.bg(), variants);
    }

    /** 按学生的修改要求重写某一页，其余页原样保留。 */
    public void editSlide(Long coursewareId, int pageNo, String instruction) {
        if (instruction == null || instruction.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请先填写修改要求");
        }
        SlideDeck deck = loadDeck(coursewareId);
        if (pageNo < 1 || pageNo > deck.pages().size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "页码超出范围");
        }
        SlidePage current = deck.pages().get(pageNo - 1);
        SlidePage revised = outlineService.revisePage(current, instruction.trim(), deck.title());
        List<SlidePage> pages = new ArrayList<>(deck.pages());
        pages.set(pageNo - 1, revised);
        SlideDeck updated = new SlideDeck(deck.title(), deck.subtitle(), pages,
                deck.cardTitle(), deck.cardSubtitle());

        Map<Integer, byte[]> images = loadImages(coursewareId, deck.pages().size());
        if (!revised.imagePrompt().isBlank()) {
            byte[] image = imageService.generate(revised.imagePrompt());
            if (image != null) {
                images.put(pageNo - 1, image);
            }
        }
        Courseware courseware = coursewareService.getRequired(coursewareId);
        // 主题与其它页排版保持不变，只让这一页重新决定版式
        PptxSlideWriter.LayoutPlan plan = resetVariant(loadPlan(coursewareId), pageNo - 1, deck.pages().size());
        try {
            int count = deck.pages().size();
            // 编辑：只有这一页内容变了，页数不变、页图不位移
            rewriteDeck(courseware, updated, images, plan,
                    new SlideRenderService.IncrementalPlan(count, count, 0, pageNo));
            log.info("课件 {} 第 {} 页已按学生要求改写", coursewareId, pageNo);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "页面修改失败", e);
        }
    }

    /** 删除某一页并重排后续页码。 */
    public void deleteSlide(Long coursewareId, int pageNo) {
        SlideDeck deck = loadDeck(coursewareId);
        if (pageNo < 1 || pageNo > deck.pages().size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "页码超出范围");
        }
        if (deck.pages().size() <= 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "至少要保留一页");
        }
        List<SlidePage> pages = new ArrayList<>(deck.pages());
        pages.remove(pageNo - 1);
        SlideDeck updated = new SlideDeck(deck.title(), deck.subtitle(), pages,
                deck.cardTitle(), deck.cardSubtitle());

        Map<Integer, byte[]> old = loadImages(coursewareId, deck.pages().size());
        Map<Integer, byte[]> images = new HashMap<>();
        for (int i = 0; i < deck.pages().size(); i++) {
            if (i == pageNo - 1) {
                continue;
            }
            byte[] image = old.get(i);
            if (image != null) {
                images.put(i < pageNo - 1 ? i : i - 1, image);
            }
        }
        PptxSlideWriter.LayoutPlan plan = loadPlan(coursewareId);
        if (plan != null && plan.variants() != null && plan.variants().size() == deck.pages().size()) {
            List<Integer> variants = new ArrayList<>(plan.variants());
            if (pageNo - 1 < variants.size()) {
                variants.remove(pageNo - 1);
            }
            plan = new PptxSlideWriter.LayoutPlan(plan.theme(), plan.bg(), variants);
        }
        Courseware courseware = coursewareService.getRequired(coursewareId);
        try {
            // 删除：零渲染，后续页图从 pageNo 起整体左移复用
            rewriteDeck(courseware, updated, images, plan,
                    new SlideRenderService.IncrementalPlan(deck.pages().size(), pages.size(), pageNo, 0));
            log.info("课件 {} 已删除第 {} 页，剩余 {} 页", coursewareId, pageNo, pages.size());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "页面删除失败", e);
        }
    }

    /** 在当前页之后插入一页与当前页语义相关的新页（仅 AI 生成课件支持）。 */
    public void insertSlide(Long coursewareId, int pageNo, String hint) {
        SlideDeck deck = loadDeck(coursewareId);
        if (pageNo < 1 || pageNo > deck.pages().size()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "页码超出范围");
        }
        SlidePage newPage = outlineService.createRelatedPage(deck, pageNo - 1, hint);
        List<SlidePage> pages = new ArrayList<>(deck.pages());
        // 0-based 下标 pageNo 即「当前页之后」
        pages.add(pageNo, newPage);
        SlideDeck updated = new SlideDeck(deck.title(), deck.subtitle(), pages,
                deck.cardTitle(), deck.cardSubtitle());

        // 后续页配图整体右移，避免新页之后的配图错位
        Map<Integer, byte[]> old = loadImages(coursewareId, deck.pages().size());
        Map<Integer, byte[]> images = new HashMap<>();
        for (Map.Entry<Integer, byte[]> entry : old.entrySet()) {
            int index = entry.getKey();
            images.put(index >= pageNo ? index + 1 : index, entry.getValue());
        }
        PptxSlideWriter.LayoutPlan plan = insertVariant(loadPlan(coursewareId), pageNo, deck.pages().size());
        Courseware courseware = coursewareService.getRequired(coursewareId);
        try {
            // 新增：后续页图从 pageNo+1 起右移腾位，再只渲染新页这一张
            rewriteDeck(courseware, updated, images, plan,
                    new SlideRenderService.IncrementalPlan(deck.pages().size(), pages.size(),
                            pageNo + 1, pageNo + 1));
            log.info("课件 {} 第 {} 页后已新增相关页，共 {} 页", coursewareId, pageNo, pages.size());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "页面新增失败", e);
        }
    }

    /** 原地更新：写入新文件、换 filePath、重置解析状态并重新入队解析，旧文件清理。 */
    private void updateExisting(Courseware courseware, Path tempFile, long size) throws IOException {
        String oldPath = courseware.getFilePath();
        String newPath = storageService.saveFile(courseId, tempFile);
        Courseware update = new Courseware();
        update.setId(courseware.getId());
        update.setFilePath(newPath);
        update.setFileSize(size);
        update.setStatus(CoursewareStatus.PENDING);
        update.setChunkCount(0);
        update.setSlideCount(0);
        update.setErrorMsg("");
        coursewareService.updateById(update);
        searchService.index(coursewareService.getById(courseware.getId()));
        if (oldPath != null && !oldPath.equals(newPath)) {
            storageService.delete(oldPath);
        }
        producer.send(new CoursewareParseMessage(courseware.getId(), newPath, "pptx"));
    }

    private Courseware createNew(String title, Path tempFile, long size) throws IOException {
        String relativePath = storageService.saveFile(courseId, tempFile);
        Courseware courseware = new Courseware();
        courseware.setCourseId(courseId);
        courseware.setFileName(fileName(title));
        courseware.setFilePath(relativePath);
        courseware.setFileType("pptx");
        courseware.setFileSize(size);
        courseware.setStatus(CoursewareStatus.PENDING);
        courseware.setChunkCount(0);
        courseware.setSlideCount(0);
        courseware.setViewCount(0);
        courseware.setPinned(false);
        coursewareService.save(courseware);
        searchService.index(courseware);
        producer.send(new CoursewareParseMessage(courseware.getId(), relativePath, "pptx"));
        return courseware;
    }

    /** 从备课对话里提取学生说过的话，作为大纲生成的背景信息。 */
    private String collectProfile(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            return "未提供";
        }
        try {
            StringBuilder builder = new StringBuilder();
            for (Message message : prepConversationService.recent(conversationId, PROFILE_LIMIT)) {
                if (message instanceof UserMessage && message.getText() != null) {
                    String text = message.getText().replaceAll("\\s+", " ").trim();
                    if (!text.isEmpty()) {
                        builder.append("- ").append(text).append('\n');
                    }
                }
            }
            return builder.isEmpty() ? "未提供" : builder.toString().trim();
        } catch (Exception e) {
            log.warn("读取备课背景失败: {}", e.getMessage());
            return "未提供";
        }
    }

    /** 文件名去掉系统不允许的字符，保证在各种系统上都能落盘。 */
    private String fileName(String title) {
        String name = title == null ? "" : title.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n]", " ");
        if (name.isBlank()) {
            name = "AI 生成课件";
        }
        if (name.length() > 60) {
            name = name.substring(0, 60);
        }
        return name + ".pptx";
    }
}
