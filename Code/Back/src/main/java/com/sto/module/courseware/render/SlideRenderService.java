package com.sto.module.courseware.render;

import com.sto.module.courseware.entity.Courseware;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * 课件页图渲染：PPTX 先经 LibreOffice headless 转 PDF，再用 PDFBox 逐页导出 PNG。
 * PDF 课件跳过 LibreOffice，直接渲染。
 */
@Slf4j
@Service
public class SlideRenderService {

    @Value("${sto.storage.root:./data/uploads}")
    private String storageRoot;

    @Value("${sto.libreoffice.enabled:true}")
    private boolean libreOfficeEnabled;

    @Value("${sto.libreoffice.soffice-path:soffice}")
    private String sofficePath;

    @Value("${sto.libreoffice.timeout-seconds:120}")
    private long timeoutSeconds;

    @Value("${sto.slide.dpi:120}")
    private int dpi;

    public int render(Courseware courseware, Path source) {
        Path slideDir = slideDir(courseware.getId());
        try {
            Files.createDirectories(slideDir);
            cleanOldImages(slideDir);
            Path pdf = source;
            long started = System.currentTimeMillis();
            if ("pptx".equalsIgnoreCase(courseware.getFileType())) {
                pdf = convertToPdf(source, slideDir);
                if (pdf == null) {
                    return 0;
                }
                log.info("课件 {} LibreOffice 转 PDF 耗时 {} ms", courseware.getId(),
                        System.currentTimeMillis() - started);
            }
            long renderStart = System.currentTimeMillis();
            int pages = renderPdf(pdf, slideDir);
            log.info("课件 {} 生成幻灯片页图 {} 张，PDF 渲染耗时 {} ms", courseware.getId(), pages,
                    System.currentTimeMillis() - renderStart);
            return pages;
        } catch (Exception e) {
            log.warn("课件 {} 幻灯片渲染失败: {}", courseware.getId(), e.getMessage());
            return 0;
        }
    }

    /**
     * 单页改动的增量渲染计划。
     *
     * @param oldCount      改动前页数
     * @param newCount      改动后页数
     * @param shiftFromPage 页图编号位移起始页（1-based），编辑填 0 表示不位移
     * @param renderPage    需要重新生成的页（1-based），删除填 0 表示完全不渲染
     */
    public record IncrementalPlan(int oldCount, int newCount, int shiftFromPage, int renderPage) {
    }

    /**
     * 增量渲染：只重画真正变化的那一页，其余页图靠文件重命名复用，
     * 跳过「清空全部页图 + 全量 PDFBox 渲染」。任何一步失败由调用方回退全量渲染，
     * 全量渲染会先清干净页图再按新 PDF 重建，不会留下半迁移状态。
     */
    public int renderIncremental(Courseware courseware, Path source, IncrementalPlan plan)
            throws IOException, InterruptedException {
        Path slideDir = slideDir(courseware.getId());
        Files.createDirectories(slideDir);
        if (plan.newCount() < plan.oldCount()) {
            shiftLeft(slideDir, plan.shiftFromPage(), plan.oldCount(), plan.newCount());
        } else if (plan.newCount() > plan.oldCount()) {
            shiftRight(slideDir, plan.shiftFromPage(), plan.oldCount());
        }
        if (plan.renderPage() > 0) {
            long started = System.currentTimeMillis();
            Path pdf = source;
            if ("pptx".equalsIgnoreCase(courseware.getFileType())) {
                pdf = convertToPdf(source, slideDir);
                if (pdf == null) {
                    throw new IOException("LibreOffice 转 PDF 失败");
                }
                log.info("课件 {} LibreOffice 转 PDF 耗时 {} ms！", courseware.getId(),
                        System.currentTimeMillis() - started);
            }
            long renderStart = System.currentTimeMillis();
            try {
                renderPdfPages(pdf, slideDir, plan.renderPage());
                log.info("课件 {} 增量渲染第 {} 页耗时 {} ms", courseware.getId(), plan.renderPage(),
                        System.currentTimeMillis() - renderStart);
            } finally {
                // 增量渲染产生的临时 PDF 用完即删，避免每次单页改动都在页图目录堆积
                if (pdf != source) {
                    try {
                        Files.deleteIfExists(pdf);
                    } catch (IOException ignored) {
                        // 清理失败不影响页图
                    }
                }
            }
        } else {
            log.info("课件 {} 删除页：零渲染，页图编号左移复用", courseware.getId());
        }
        return plan.newCount();
    }

    /** 删除：page-(i+1).png → page-i.png，从前往后覆盖，再删掉末页。 */
    private void shiftLeft(Path slideDir, int fromPage, int oldCount, int newCount) throws IOException {
        if (fromPage < 1) {
            throw new IOException("删除页缺少位移起始页");
        }
        for (int i = fromPage; i <= newCount; i++) {
            Files.move(slideDir.resolve("page-" + (i + 1) + ".png"),
                    slideDir.resolve("page-" + i + ".png"),
                    StandardCopyOption.REPLACE_EXISTING);
        }
        Files.deleteIfExists(slideDir.resolve("page-" + oldCount + ".png"));
    }

    /** 新增：page-i.png → page-(i+1).png，从后往前避免覆盖，腾出的位置留给新页。 */
    private void shiftRight(Path slideDir, int fromPage, int oldCount) throws IOException {
        if (fromPage < 1) {
            throw new IOException("新增页缺少位移起始页");
        }
        for (int i = oldCount; i >= fromPage; i--) {
            Files.move(slideDir.resolve("page-" + i + ".png"),
                    slideDir.resolve("page-" + (i + 1) + ".png"),
                    StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** 只把 PDF 的指定页导出成 page-N.png，其余页图完全不碰。 */
    private void renderPdfPages(Path pdf, Path slideDir, int pageNo) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            int index = pageNo - 1;
            if (index < 0 || index >= document.getNumberOfPages()) {
                throw new IOException("PDF 缺少第 " + pageNo + " 页");
            }
            BufferedImage image = renderer.renderImageWithDPI(index, dpi);
            ImageIO.write(image, "png", slideDir.resolve("page-" + pageNo + ".png").toFile());
        }
    }

    public Path slidePath(Long coursewareId, int pageNo) {
        return slideDir(coursewareId).resolve("page-" + pageNo + ".png");
    }

    /** AI 生成课件时写入的每页标题清单，供右侧讲稿栏显示真实页标题。 */
    public Path outlinePath(Long coursewareId) {
        return slideDir(coursewareId).resolve("outline.json");
    }

    /** AI 生成课件的完整语义大纲，单页编辑/删除时据此重建整份 pptx。 */
    public Path deckPath(Long coursewareId) {
        return slideDir(coursewareId).resolve("deck.json");
    }

    /** 生成时选定的配色主题与每页排版变体，编辑单页时沿用，避免整份课件换色。 */
    public Path layoutPath(Long coursewareId) {
        return slideDir(coursewareId).resolve("layout.json");
    }

    /** 生成时用到的配图，编辑单页时复用其余页的原图。 */
    public Path imageDir(Long coursewareId) {
        return slideDir(coursewareId).resolve("images");
    }

    /** 课堂讲解流程（聚光、语音节点），由 deck 的讲者备注生成。 */
    public Path lecturePath(Long coursewareId) {
        return slideDir(coursewareId).resolve("lecture.json");
    }

    /** 删除课件时清理已渲染的页图目录。 */
    public void deleteSlides(Long coursewareId) {
        Path slideDir = slideDir(coursewareId);
        if (!Files.exists(slideDir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(slideDir)) {
            paths.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            log.warn("删除页图失败: {}", path);
                        }
                    });
        } catch (IOException e) {
            log.warn("清理页图目录失败: {}", e.getMessage());
        }
    }

    private Path slideDir(Long coursewareId) {
        return Paths.get(storageRoot, "slides", String.valueOf(coursewareId));
    }

    /**
     * LibreOffice 复用同一份用户配置目录：Windows 下每次新建配置要十几秒，
     * 复用后转换基本只剩启动与转码时间。同一配置目录不能被两个实例同时使用，转换串行。
     */
    private static final Object LO_LOCK = new Object();

    private Path convertToPdf(Path source, Path slideDir) throws IOException, InterruptedException {
        if (!libreOfficeEnabled) {
            log.warn("LibreOffice 未启用，跳过 PPTX 转 PDF");
            return null;
        }
        String baseName = source.getFileName().toString().replaceAll("\\.[^.]+$", "");
        Path profile = sharedProfileDir();
        List<String> command = List.of(
                sofficePath,
                "-env:UserInstallation=" + profile.toUri(),
                "--headless",
                "--norestore",
                "--convert-to",
                "pdf",
                "--outdir",
                slideDir.toString(),
                source.toAbsolutePath().toString());
        synchronized (LO_LOCK) {
            Process process;
            try {
                process = new ProcessBuilder(command).redirectErrorStream(true).start();
            } catch (IOException e) {
                log.warn("无法启动 LibreOffice({})，请安装或配置 sto.libreoffice.soffice-path: {}",
                        sofficePath, e.getMessage());
                return null;
            }
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("LibreOffice 转换超时（{} 秒）", timeoutSeconds);
                return null;
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                log.warn("LibreOffice 转换失败，exit={}，output={}", process.exitValue(), output);
                return null;
            }
            Path pdf = slideDir.resolve(baseName + ".pdf");
            if (!Files.exists(pdf)) {
                log.warn("LibreOffice 未产出 PDF，output={}", output);
                return null;
            }
            return pdf;
        }
    }

    private Path sharedProfileDir() throws IOException {
        Path dir = Paths.get(storageRoot, "slides", ".lo-profile");
        Files.createDirectories(dir);
        return dir;
    }

    private int renderPdf(Path pdf, Path slideDir) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pages = document.getNumberOfPages();
            for (int pageIndex = 0; pageIndex < pages; pageIndex++) {
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, dpi);
                ImageIO.write(image, "png", slideDir.resolve("page-" + (pageIndex + 1) + ".png").toFile());
            }
            return pages;
        }
    }

    private void cleanOldImages(Path slideDir) {
        try (Stream<Path> files = Files.list(slideDir)) {
            files.filter(path -> path.getFileName().toString().matches("page-\\d+\\.png"))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            log.warn("删除旧页图失败: {}", path);
                        }
                    });
        } catch (IOException e) {
            log.warn("清理旧页图失败: {}", e.getMessage());
        }
    }
}
