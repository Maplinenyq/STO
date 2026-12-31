package com.sto.module.courseware.generate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PptxSlideWriterTest {

    @TempDir
    Path tempDir;

    private static SlideBlock block(String title, String detail) {
        return new SlideBlock(title, detail, "", List.of("要点一", "要点二"));
    }

    private static SlideDeck sampleDeck() {
        SlideBlock code = new SlideBlock("线程池提交任务", "通过 execute 提交任务，线程池按规则复用线程。",
                "ExecutorService pool = Executors.newFixedThreadPool(4);\n"
                + "for (int i = 0; i < 10; i++) {\n"
                + "    int taskNo = i;\n"
                + "    pool.execute(() -> {\n"
                + "        System.out.println(\"task \" + taskNo);\n"
                + "    });\n"
                + "}\n"
                + "pool.shutdown();\n"
                + "pool.awaitTermination(5, TimeUnit.SECONDS);", List.of());
        List<SlidePage> pages = List.of(
                new SlidePage(SlidePage.KIND_COVER, "Java 线程池：从原理到实战", List.of("由 STO 小枫助教智能生成"),
                        List.of(), "", "开场", ""),
                new SlidePage(SlidePage.KIND_CONCEPT, "两种实现方式对比", List.of(),
                        List.of(block("直接 new Thread", "每次请求都创建新线程，创建和销毁开销大，难以控制并发数量。"),
                                block("线程池复用", "预先创建并复用线程，能控制并发上限、队列长度与拒绝策略。")),
                        "", "讲清差异", SlideTemplateRegistry.COMPARE_TWO_COL),
                new SlidePage(SlidePage.KIND_CONCEPT, "提交任务的三个步骤", List.of(),
                        List.of(block("创建线程池", "指定核心线程数、最大线程数与任务队列。"),
                                block("提交任务", "调用 execute 或 submit 将任务交给线程池。"),
                                block("关闭线程池", "调用 shutdown 等待任务执行完后退出。")),
                        "", "按步骤讲", SlideTemplateRegistry.PROCESS_STEPS),
                new SlidePage(SlidePage.KIND_PRACTICE, "四个练习步骤", List.of(),
                        List.of(block("步骤一", "设置核心线程数并观察输出。"), block("步骤二", "提交十个任务观察复用。"),
                                block("步骤三", "修改队列长度观察拒绝行为。"), block("步骤四", "关闭线程池并检查状态。")),
                        "", "动手练习", SlideTemplateRegistry.PROCESS_STEPS),
                new SlidePage(SlidePage.KIND_CONCEPT, "五个核心参数", List.of(),
                        List.of(block("corePoolSize", "核心线程数量。"), block("maximumPoolSize", "最大线程数量。"),
                                block("keepAliveTime", "空闲线程存活时间。"), block("workQueue", "任务等待队列。"),
                                block("handler", "拒绝策略。")),
                        "", "逐项说明", SlideTemplateRegistry.PROCESS_STEPS),
                new SlidePage(SlidePage.KIND_EXAMPLE, "提交任务示例", List.of(),
                        List.of(code, block("关键点", "提交后任务由线程池内部调度，不需要手动创建线程。")),
                        "", "边讲边看", SlideTemplateRegistry.CODE_FOCUS),
                new SlidePage(SlidePage.KIND_CONCEPT, "三个关键数字", List.of(),
                        List.of(block("60s", "空闲线程的默认存活时间。"), block("4 个", "默认固定线程池的线程数。"),
                                block("1000", "有界队列常见容量示例。")),
                        "", "记住数字", SlideTemplateRegistry.STAT_CARDS),
                new SlidePage(SlidePage.KIND_SUMMARY, "本课总结", List.of(),
                        List.of(block("复用线程", "线程池避免频繁创建与销毁线程。"),
                                block("控制并发", "通过队列和线程数限制资源占用。"),
                                block("明确拒绝", "队列满且线程满时执行拒绝策略。"),
                                block("及时关闭", "使用完成后 shutdown 释放资源。")),
                        "", "回顾全课", SlideTemplateRegistry.SUMMARY_TAKEAWAYS),
                // 旧数据：没有 layout，仍走原来的通用卡片版式
                new SlidePage(SlidePage.KIND_CONCEPT, "旧版页面", List.of("旧要点一", "旧要点二"),
                        List.of(block("旧块一", "旧数据没有 layout 字段也能正常渲染。"),
                                block("旧块二", "渲染器回退到通用卡片版式。")),
                        "", "兼容", ""),
                // 非法 layout：块数不满足 concept-compare，应回退通用版式
                new SlidePage(SlidePage.KIND_CONCEPT, "非法版式回退", List.of(),
                        List.of(block("块一", "说明一"), block("块二", "说明二"), block("块三", "说明三")),
                        "", "回退", SlideTemplateRegistry.COMPARE_TWO_COL)
        );
        return new SlideDeck("Java 线程池：从原理到实战", "理解线程池的复用、控制与关闭策略", pages);
    }

    @Test
    void shouldRenderAllSemanticLayoutsIntoPptx() throws Exception {
        SlideDeck deck = sampleDeck();
        Path target = tempDir.resolve("templates.pptx");
        PptxSlideWriter writer = new PptxSlideWriter();

        // 固定主题和背景，保证测试可复现
        PptxSlideWriter.LayoutPlan plan = writer.write(deck, Map.of(), target,
                new PptxSlideWriter.LayoutPlan(0, 0, List.of()));

        assertThat(Files.size(target)).isGreaterThan(0);
        assertThat(plan.variants()).hasSize(deck.pages().size());
        try (InputStream in = Files.newInputStream(target); XMLSlideShow ppt = new XMLSlideShow(in)) {
            assertThat(ppt.getSlides()).hasSize(deck.pages().size());
            ppt.getSlides().forEach(slide -> assertThat(slide.getShapes()).isNotEmpty());
        }
    }

    @Test
    void shouldKeepLegacyJsonCompatibleAndRoundTripLayout() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        SlidePage legacy = mapper.readValue(
                "{\"kind\":\"concept\",\"title\":\"旧页面\",\"points\":[],\"blocks\":[]}", SlidePage.class);
        assertThat(legacy.layout()).isEmpty();

        SlidePage page = new SlidePage(SlidePage.KIND_CONCEPT, "对比", List.of(), List.of(), "", "",
                SlideTemplateRegistry.COMPARE_TWO_COL);
        SlidePage restored = mapper.readValue(mapper.writeValueAsString(page), SlidePage.class);
        assertThat(restored.layout()).isEqualTo(SlideTemplateRegistry.COMPARE_TWO_COL);
    }

    @Test
    void shouldFollowBrightnessPreferenceForNewDeck() throws Exception {
        SlideDeck deck = new SlideDeck("主题", "副标题", List.of(
                new SlidePage(SlidePage.KIND_COVER, "封面", List.of(), List.of(), "", "", "")));

        PptxSlideWriter.LayoutPlan light = new PptxSlideWriter().write(deck, Map.of(),
                tempDir.resolve("light.pptx"), null, false);
        PptxSlideWriter.LayoutPlan dark = new PptxSlideWriter().write(deck, Map.of(),
                tempDir.resolve("dark.pptx"), null, true);

        assertThat(light.theme()).isBetween(0, 2);
        assertThat(dark.theme()).isBetween(3, 5);
    }
}
