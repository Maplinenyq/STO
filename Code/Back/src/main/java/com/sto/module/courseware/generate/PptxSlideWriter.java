package com.sto.module.courseware.generate;

import org.apache.poi.sl.usermodel.PictureData;
import org.apache.poi.sl.usermodel.ShapeType;
import org.apache.poi.sl.usermodel.TextParagraph.TextAlign;
import org.apache.poi.sl.usermodel.VerticalAlignment;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFAutoShape;
import org.apache.poi.xslf.usermodel.XSLFPictureData;
import org.apache.poi.xslf.usermodel.XSLFPictureShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xslf.usermodel.XSLFTextParagraph;
import org.apache.poi.xslf.usermodel.XSLFTextRun;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 把语义大纲渲染成 pptx：坐标、配色、字号都在这里统一，
 * 大模型只负责"讲什么"，不负责"摆在哪"，版面不会因为模型发挥而崩。
 *
 * v5 视觉：每次生成随机挑一套配色（亮色 / 暗色各 3 套）与一种背景底纹（5 种），
 * 内容页按块数 2-5 随机排版（上下、左右、三栏、2×2、四列、通栏混排），
 * 卡片字号随卡片宽高自适应；配图只出现在封面与章节页，缺图自动降级纯排版。
 */
@Component
public class PptxSlideWriter {

    private static final int PAGE_W = 960;
    private static final int PAGE_H = 540;
    private static final double MARGIN = 72;

    private static final String FONT = "Microsoft YaHei";
    private static final String CODE_FONT = "Consolas";

    /** 一套完整配色；dark 决定文字与图片衬底的反色策略。 */
    private record Theme(boolean dark,
                         Color bgFrom, Color bgTo, Color ring, Color glow,
                         Color primary, Color primarySoft, Color primaryLight,
                         Color card, Color cardLine, Color shadow,
                         Color text, Color muted, Color numeral, Color track,
                         Color codeBg, Color codeText) {
    }

    private static final List<Theme> THEMES = List.of(
            // 亮色 · 雾紫
            new Theme(false,
                    new Color(0xEF, 0xEA, 0xFC), new Color(0xFF, 0xFF, 0xFF),
                    new Color(0xC9, 0xBF, 0xE9), new Color(0xA7, 0x8B, 0xFA),
                    new Color(0x7C, 0x6B, 0xB0), new Color(0xA7, 0x8B, 0xFA), new Color(0xED, 0xE9, 0xF8),
                    new Color(0xFF, 0xFF, 0xFF), new Color(0xE6, 0xE1, 0xF3), new Color(0xDD, 0xD6, 0xEE),
                    new Color(0x2E, 0x2A, 0x3B), new Color(0x6B, 0x65, 0x80), new Color(0xD8, 0xD1, 0xEC),
                    new Color(0xEB, 0xE8, 0xF2), new Color(0x2E, 0x2A, 0x3B), new Color(0xB9, 0xEE, 0xD2)),
            // 亮色 · 海蓝
            new Theme(false,
                    new Color(0xE8, 0xF0, 0xFB), new Color(0xFF, 0xFF, 0xFF),
                    new Color(0xBB, 0xD2, 0xEC), new Color(0x8F, 0xBB, 0xE8),
                    new Color(0x3F, 0x6E, 0xA5), new Color(0x78, 0xA9, 0xDA), new Color(0xEA, 0xF2, 0xFC),
                    new Color(0xFF, 0xFF, 0xFF), new Color(0xDC, 0xE7, 0xF5), new Color(0xCF, 0xDD, 0xEE),
                    new Color(0x1F, 0x2A, 0x38), new Color(0x5E, 0x6E, 0x80), new Color(0xC9, 0xDA, 0xEC),
                    new Color(0xE4, 0xED, 0xF7), new Color(0x1F, 0x2A, 0x38), new Color(0xB9, 0xE6, 0xD2)),
            // 亮色 · 暖沙
            new Theme(false,
                    new Color(0xFC, 0xF1, 0xE6), new Color(0xFF, 0xFF, 0xFF),
                    new Color(0xEC, 0xD3, 0xBC), new Color(0xE8, 0xB4, 0x8F),
                    new Color(0xA9, 0x63, 0x3A), new Color(0xD9, 0x9A, 0x63), new Color(0xFB, 0xEF, 0xE4),
                    new Color(0xFF, 0xFF, 0xFF), new Color(0xF0, 0xE1, 0xD2), new Color(0xEE, 0xDC, 0xCB),
                    new Color(0x33, 0x28, 0x1F), new Color(0x7A, 0x6A, 0x5C), new Color(0xEC, 0xD9, 0xC6),
                    new Color(0xF2, 0xE7, 0xDA), new Color(0x33, 0x28, 0x1F), new Color(0xC7, 0xEB, 0xC0)),
            // 暗色 · 深紫
            new Theme(true,
                    new Color(0x1B, 0x16, 0x30), new Color(0x2B, 0x23, 0x44),
                    new Color(0x4A, 0x3C, 0x74), new Color(0x7B, 0x5C, 0xE0),
                    new Color(0xB9, 0xA6, 0xFF), new Color(0xD0, 0xC4, 0xFF), new Color(0x33, 0x2B, 0x52),
                    new Color(0x2A, 0x24, 0x40), new Color(0x3C, 0x34, 0x59), new Color(0x14, 0x10, 0x1F),
                    new Color(0xF2, 0xEF, 0xFA), new Color(0xB3, 0xAA, 0xCB), new Color(0x45, 0x3B, 0x6B),
                    new Color(0x33, 0x2C, 0x4E), new Color(0x12, 0x0F, 0x1E), new Color(0xA6, 0xE3, 0xC0)),
            // 暗色 · 深蓝
            new Theme(true,
                    new Color(0x12, 0x1B, 0x2B), new Color(0x1E, 0x2B, 0x40),
                    new Color(0x2F, 0x47, 0x67), new Color(0x5B, 0x8C, 0xFF),
                    new Color(0x8F, 0xB6, 0xFF), new Color(0xB3, 0xCE, 0xFF), new Color(0x24, 0x33, 0x4C),
                    new Color(0x1D, 0x2A, 0x3E), new Color(0x2C, 0x3D, 0x57), new Color(0x0D, 0x14, 0x20),
                    new Color(0xEA, 0xF1, 0xFB), new Color(0xA3, 0xB4, 0xCB), new Color(0x33, 0x47, 0x65),
                    new Color(0x26, 0x35, 0x4B), new Color(0x0B, 0x11, 0x1C), new Color(0xA8, 0xE6, 0xC6)),
            // 暗色 · 深绿
            new Theme(true,
                    new Color(0x12, 0x1E, 0x1B), new Color(0x1C, 0x2E, 0x29),
                    new Color(0x2F, 0x4B, 0x43), new Color(0x4F, 0xC0, 0xA0),
                    new Color(0x8F, 0xE0, 0xC6), new Color(0xB6, 0xEF, 0xDC), new Color(0x23, 0x38, 0x2F),
                    new Color(0x1B, 0x2C, 0x27), new Color(0x2A, 0x40, 0x3A), new Color(0x0C, 0x15, 0x12),
                    new Color(0xE9, 0xF5, 0xF0), new Color(0xA0, 0xB8, 0xB0), new Color(0x31, 0x47, 0x3F),
                    new Color(0x24, 0x37, 0x31), new Color(0x0A, 0x12, 0x11), new Color(0xC0, 0xEB, 0xC4)));

    private Theme theme;
    private int bg;
    private byte[] contentBg;
    private byte[] coverBg;

    /** 背景样式：配色之外再随机挑一种底纹，避免每份课件背景都一样。 */
    private static final int BACKGROUND_STYLES = 5;

    /** 主题、背景与每页排版变体：持久化后，编辑单页时其它页的配色和排版都不会变。 */
    public record LayoutPlan(int theme, int bg, List<Integer> variants) {
        public int variantOf(int index) {
            return variants != null && index >= 0 && index < variants.size() ? variants.get(index) : -1;
        }
    }

    /** images：key 为页序号（0-based），value 为该页配图 PNG 字节；无图的页不放 key。 */
    public LayoutPlan write(SlideDeck deck, Map<Integer, byte[]> images, Path target, LayoutPlan plan)
            throws IOException {
        // 有历史排版方案时沿用原主题与背景；首次生成才随机挑一套
        int themeIndex = plan != null && plan.theme() >= 0 && plan.theme() < THEMES.size()
                ? plan.theme()
                : ThreadLocalRandom.current().nextInt(THEMES.size());
        int bgIndex = plan != null && plan.bg() >= 0 && plan.bg() < BACKGROUND_STYLES
                ? plan.bg()
                : ThreadLocalRandom.current().nextInt(BACKGROUND_STYLES);
        theme = THEMES.get(themeIndex);
        bg = bgIndex;
        List<Integer> variants = new java.util.ArrayList<>();
        contentBg = renderBackground(false);
        coverBg = renderBackground(true);
        try (XMLSlideShow ppt = new XMLSlideShow()) {
            ppt.setPageSize(new Dimension(PAGE_W, PAGE_H));
            int total = deck.pages().size();
            int pageNo = 1;
            int sectionNo = 0;
            for (int i = 0; i < deck.pages().size(); i++) {
                SlidePage page = deck.pages().get(i);
                byte[] image = images.get(i);
                XSLFSlide slide = ppt.createSlide();
                paintBackground(slide, SlidePage.KIND_COVER.equals(page.kind()));
                String kind = page.kind();
                if (SlidePage.KIND_COVER.equals(kind)) {
                    int coverVariant = plan == null ? -1 : plan.variantOf(i);
                    variants.add(cover(slide, deck, page, image, coverVariant));
                } else if (SlidePage.KIND_SECTION.equals(kind)) {
                    int sectionVariant = plan == null ? -1 : plan.variantOf(i);
                    variants.add(section(slide, page, ++sectionNo, image, sectionVariant));
                } else {
                    variants.add(content(slide, page, plan == null ? -1 : plan.variantOf(i)));
                }
                footer(slide, deck, pageNo, total);
                pageNo++;
            }
            Files.createDirectories(target.getParent());
            try (OutputStream out = Files.newOutputStream(target)) {
                ppt.write(out);
            }
        } finally {
            theme = null;
            bg = 0;
            contentBg = null;
            coverBg = null;
        }
        return new LayoutPlan(themeIndex, bgIndex, variants);
    }

    /** Java 2D 画背景：按 bg 在几种底纹中选一种，颜色全部跟随主题。 */
    private byte[] renderBackground(boolean cover) throws IOException {
        int w = PAGE_W * 2;
        int h = PAGE_H * 2;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double factor = theme.dark() ? 1.5 : 1.0;
        switch (bg) {
            case 1 -> backgroundCornerGlow(g, w, h, cover, factor);
            case 2 -> backgroundDiagonalStripes(g, w, h, cover, factor);
            case 3 -> backgroundArch(g, w, h, cover, factor);
            case 4 -> backgroundGrid(g, w, h, cover, factor);
            default -> backgroundRings(g, w, h, cover, factor);
        }
        // 顶部细渐变条：所有底纹共用，保证视觉统一
        g.setPaint(new GradientPaint(0, 0, theme.primary(), w, 0, theme.primarySoft()));
        g.fillRect(0, 0, w, 14);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    /** 底纹 0：对角渐变 + 右上双圆环 + 左下柔光斑。 */
    private void backgroundRings(Graphics2D g, int w, int h, boolean cover, double factor) {
        g.setPaint(new GradientPaint(0, 0, theme.bgFrom(), w, h, theme.bgTo()));
        g.fillRect(0, 0, w, h);
        g.setColor(alpha(theme.ring(), (int) ((cover ? 165 : 120) * factor)));
        g.setStroke(new BasicStroke(5f));
        g.drawOval(w - 340, -180, 520, 520);
        g.setColor(alpha(theme.ring(), (int) ((cover ? 150 : 105) * factor)));
        g.drawOval(w - 200, -60, 260, 260);
        if (cover) {
            g.setColor(alpha(theme.ring(), (int) (110 * factor)));
            g.fillOval(w - 150, 40, 120, 120);
        }
        for (int i = 6; i >= 1; i--) {
            int r = 90 * i;
            g.setColor(alpha(theme.glow(), (int) ((cover ? 18 : 12) * factor)));
            g.fillOval(-r / 2, h - r / 2 - 160, r, r);
        }
    }

    /** 底纹 1：竖向渐变 + 右下大圆色块 + 左下细圆环。 */
    private void backgroundCornerGlow(Graphics2D g, int w, int h, boolean cover, double factor) {
        g.setPaint(new GradientPaint(0, 0, theme.bgFrom(), 0, h, theme.bgTo()));
        g.fillRect(0, 0, w, h);
        int r = cover ? 1080 : 860;
        g.setColor(alpha(theme.glow(), (int) ((cover ? 30 : 22) * factor)));
        g.fillOval(w - r / 2 - 120, h - r / 2 + 60, r, r);
        g.setColor(alpha(theme.ring(), (int) (135 * factor)));
        g.setStroke(new BasicStroke(5f));
        g.drawOval(-180, h - 520, 620, 620);
        if (cover) {
            g.setColor(alpha(theme.primarySoft(), (int) (60 * factor)));
            g.fillOval(w - 420, 120, 90, 90);
        }
    }

    /** 底纹 2：纯色底 + 45° 斜条纹 + 左下大圆柔光。 */
    private void backgroundDiagonalStripes(Graphics2D g, int w, int h, boolean cover, double factor) {
        g.setColor(theme.bgFrom());
        g.fillRect(0, 0, w, h);
        g.setColor(alpha(theme.ring(), (int) ((cover ? 44 : 32) * factor)));
        g.setStroke(new BasicStroke(14f));
        for (int x = -h; x < w; x += 110) {
            g.drawLine(x, h, x + h, 0);
        }
        int r = cover ? 980 : 760;
        g.setColor(alpha(theme.glow(), (int) ((cover ? 34 : 26) * factor)));
        g.fillOval(-r / 3, h - r + 120, r, r);
    }

    /** 底纹 3：竖向渐变 + 顶部大拱形圆 + 右下柔光。 */
    private void backgroundArch(Graphics2D g, int w, int h, boolean cover, double factor) {
        g.setPaint(new GradientPaint(0, 0, theme.bgFrom(), w, h, theme.bgTo()));
        g.fillRect(0, 0, w, h);
        int r = cover ? 1560 : 1320;
        g.setColor(alpha(theme.primarySoft(), (int) ((cover ? 34 : 24) * factor)));
        g.fillOval(w / 2 - r / 2, -r * 3 / 5, r, r);
        g.setColor(alpha(theme.ring(), (int) (140 * factor)));
        g.setStroke(new BasicStroke(6f));
        g.drawOval(w / 2 - r / 2, -r * 3 / 5, r, r);
        g.setColor(alpha(theme.glow(), (int) ((cover ? 26 : 20) * factor)));
        g.fillOval(w - 420, h - 380, 620, 620);
    }

    /** 底纹 4：浅色网格 + 左上大圆 + 右下圆角方块。 */
    private void backgroundGrid(Graphics2D g, int w, int h, boolean cover, double factor) {
        g.setColor(theme.bgFrom());
        g.fillRect(0, 0, w, h);
        g.setColor(alpha(theme.ring(), (int) ((cover ? 46 : 34) * factor)));
        int step = 64;
        for (int x = 0; x < w; x += step) {
            g.fillRect(x, 0, 2, h);
        }
        for (int y = 0; y < h; y += step) {
            g.fillRect(0, y, w, 2);
        }
        g.setColor(alpha(theme.glow(), (int) ((cover ? 30 : 22) * factor)));
        g.fillOval(-360, -360, 900, 900);
        g.setColor(alpha(theme.primarySoft(), (int) ((cover ? 60 : 40) * factor)));
        g.fillRoundRect(w - 460, h - 360, 320, 320, 72, 72);
    }

    private Color alpha(Color color, int a) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, Math.max(0, a)));
    }

    private void paintBackground(XSLFSlide slide, boolean cover) throws IOException {
        byte[] data = cover ? coverBg : contentBg;
        XSLFPictureData pictureData =
                slide.getSlideShow().addPicture(data, PictureData.PictureType.PNG);
        XSLFPictureShape picture = slide.createPicture(pictureData);
        picture.setAnchor(new Rectangle2D.Double(0, 0, PAGE_W, PAGE_H));
    }

    /** 页面插图：先抠成透明底再放，任意配色下都不会出现白色方块。 */
    private void pageImage(XSLFSlide slide, byte[] image, double x, double y, double w, double h)
            throws IOException {
        if (image == null || image.length == 0) {
            return;
        }
        byte[] transparent = toTransparent(image);
        XSLFPictureData data = slide.getSlideShow().addPicture(transparent, PictureData.PictureType.PNG);
        XSLFPictureShape picture = slide.createPicture(data);
        // 居中按比例缩放到给定区域内
        Dimension src = imageSize(transparent);
        double scale = Math.min(w / src.getWidth(), h / src.getHeight());
        double dw = src.getWidth() * scale;
        double dh = src.getHeight() * scale;
        picture.setAnchor(new Rectangle2D.Double(x + (w - dw) / 2, y + (h - dh) / 2, dw, dh));
    }

    /**
     * 把纯白背景抠成透明：从四边向内做连通扩散，只清掉与边缘相连的近白像素，
     * 插画内部的白色（衣服、纸面等）不会被误伤。失败时返回原图。
     */
    private byte[] toTransparent(byte[] source) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(source));
            if (src == null) {
                return source;
            }
            int w = src.getWidth();
            int h = src.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(src, 0, 0, null);
            g.dispose();
            boolean[] visited = new boolean[w * h];
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            for (int x = 0; x < w; x++) {
                enqueueWhite(out, visited, queue, x, 0, w, h);
                enqueueWhite(out, visited, queue, x, h - 1, w, h);
            }
            for (int y = 0; y < h; y++) {
                enqueueWhite(out, visited, queue, 0, y, w, h);
                enqueueWhite(out, visited, queue, w - 1, y, w, h);
            }
            while (!queue.isEmpty()) {
                int index = queue.poll();
                int cx = index % w;
                int cy = index / w;
                out.setRGB(cx, cy, 0x00FFFFFF);
                enqueueWhite(out, visited, queue, cx + 1, cy, w, h);
                enqueueWhite(out, visited, queue, cx - 1, cy, w, h);
                enqueueWhite(out, visited, queue, cx, cy + 1, w, h);
                enqueueWhite(out, visited, queue, cx, cy - 1, w, h);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            ImageIO.write(out, "png", buffer);
            return buffer.toByteArray();
        } catch (Exception e) {
            return source;
        }
    }

    private void enqueueWhite(BufferedImage image, boolean[] visited, ArrayDeque<Integer> queue,
                              int x, int y, int w, int h) {
        if (x < 0 || y < 0 || x >= w || y >= h) {
            return;
        }
        int index = y * w + x;
        if (visited[index]) {
            return;
        }
        visited[index] = true;
        if (!nearWhite(image.getRGB(x, y))) {
            return;
        }
        queue.add(index);
    }

    /** 高亮度 + 低饱和才视为背景白，避免把浅灰线条也清掉。 */
    private boolean nearWhite(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return min >= 224 && max - min <= 18;
    }

    private Dimension imageSize(byte[] image) throws IOException {
        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(image));
        return buffered == null ? new Dimension(1, 1)
                : new Dimension(buffered.getWidth(), buffered.getHeight());
    }

    /** 封面：三种文字编排随机选，配图始终在右侧；返回本次实际使用的变体。 */
    private int cover(XSLFSlide slide, SlideDeck deck, SlidePage page, byte[] image, int fixedVariant)
            throws IOException {
        boolean withImage = image != null && image.length > 0;
        String subtitle = isBlank(deck.subtitle()) ? "由 STO 小枫助教智能生成" : deck.subtitle();
        double textW = withImage ? 470 : 730;
        int variant = fixedVariant >= 0 ? Math.min(fixedVariant, 2)
                : ThreadLocalRandom.current().nextInt(3);
        switch (variant) {
            case 1 -> {
                // 副标题在上，短横线引出大标题
                text(slide, subtitle, MARGIN + 34, 150, textW, 58, 17, false, theme.muted(), TextAlign.LEFT);
                rect(slide, MARGIN + 34, 216, 56, 5, theme.primary());
                rect(slide, MARGIN + 100, 216, 20, 5, theme.numeral());
                text(slide, page.title(), MARGIN + 32, 240, textW + (withImage ? 0 : 80), 150, 44, true,
                        theme.text(), TextAlign.LEFT);
                badge(slide, "STO 智能课堂 · AI 生成", MARGIN + 34, 404, 210, 34);
            }
            case 2 -> {
                // 重心下移：标题在最下方
                text(slide, subtitle, MARGIN + 34, 246, textW, 58, 17, false, theme.muted(), TextAlign.LEFT);
                text(slide, page.title(), MARGIN + 32, 300, textW + (withImage ? 0 : 60), 150, 46, true,
                        theme.text(), TextAlign.LEFT);
                rect(slide, MARGIN + 34, 452, 90, 5, theme.primary());
                XSLFAutoShape dot = autoShape(slide, ShapeType.ELLIPSE, MARGIN + 136, 444, 20, 20);
                dot.setFillColor(theme.primaryLight());
                badge(slide, "STO 智能课堂 · AI 生成", MARGIN + 34, 108, 210, 34);
            }
            default -> {
                // 左侧竖条 + 标题 + 副标题
                rect(slide, MARGIN, 108, 9, 168, theme.primary());
                text(slide, page.title(), MARGIN + 32, 100, textW + (withImage ? 0 : 60), 130,
                        withImage ? 38 : 44, true, theme.text(), TextAlign.LEFT);
                text(slide, subtitle, MARGIN + 34, 238, textW, 58, 18, false, theme.muted(), TextAlign.LEFT);
                rect(slide, MARGIN + 34, 330, 56, 5, theme.primary());
                rect(slide, MARGIN + 100, 330, 20, 5, theme.numeral());
                badge(slide, "STO 智能课堂 · AI 生成", MARGIN + 34, 354, 210, 34);
                if (!withImage) {
                    XSLFAutoShape b1 = autoShape(slide, ShapeType.ROUND_RECT, MARGIN + 6, 430, 52, 52);
                    b1.setFillColor(theme.primaryLight());
                    XSLFAutoShape b2 = autoShape(slide, ShapeType.ROUND_RECT, MARGIN + 70, 452, 26, 26);
                    b2.setFillColor(theme.numeral());
                }
            }
        }
        if (withImage) {
            pageImage(slide, image, 560, 96, 320, 300);
        }
        return variant;
    }

    /** 章节页：三种序号/标题编排随机选；有配图时右侧放图。 */
    private int section(XSLFSlide slide, SlidePage page, int index, byte[] image, int fixedVariant)
            throws IOException {
        boolean withImage = image != null && image.length > 0;
        double textW = withImage ? 520 : 800;
        String no = String.format("%02d", index);
        int variant = fixedVariant >= 0 ? Math.min(fixedVariant, 2)
                : ThreadLocalRandom.current().nextInt(3);
        switch (variant) {
            case 1 -> {
                // 序号与标题同行
                text(slide, no, MARGIN - 4, 226, 160, 120, 70, true, theme.numeral(), TextAlign.LEFT);
                text(slide, page.title(), MARGIN + 160, 244, textW - 160, 96, 31, true, theme.text(),
                        TextAlign.LEFT);
                rect(slide, MARGIN + 162, 344, 56, 5, theme.primary());
                if (!page.points().isEmpty()) {
                    text(slide, String.join("  ·  ", page.points()), MARGIN + 162, 364, textW - 184, 42, 13,
                            false, theme.muted(), TextAlign.LEFT);
                }
            }
            case 2 -> {
                // 居中排版
                text(slide, no, MARGIN, 148, textW, 120, 74, true, theme.numeral(), TextAlign.CENTER);
                text(slide, page.title(), MARGIN, 274, textW, 84, 33, true, theme.text(), TextAlign.CENTER);
                rect(slide, MARGIN + textW / 2 - 28, 366, 56, 5, theme.primary());
                if (!page.points().isEmpty()) {
                    text(slide, String.join("  ·  ", page.points()), MARGIN, 384, textW, 42, 13, false,
                            theme.muted(), TextAlign.CENTER);
                }
            }
            default -> {
                // 大序号在上、标题在下
                text(slide, no, MARGIN - 4, 118, 260, 150, 84, true, theme.numeral(), TextAlign.LEFT);
                text(slide, page.title(), MARGIN, 276, textW, 80, 34, true, theme.text(), TextAlign.LEFT);
                rect(slide, MARGIN + 2, 366, 56, 5, theme.primary());
                if (!page.points().isEmpty()) {
                    text(slide, String.join("  ·  ", page.points()), MARGIN + 2, 384, textW - 24, 42, 13,
                            false, theme.muted(), TextAlign.LEFT);
                }
            }
        }
        if (withImage) {
            pageImage(slide, image, 624, 128, 268, 300);
        }
        return variant;
    }

    /** 内容页：标题 + 2-5 个大块，布局按 variant 固定或随机；返回本页实际使用的 variant。 */
    private int content(XSLFSlide slide, SlidePage page, int fixedVariant) {
        badge(slide, kindLabel(page.kind()), 806, 44, 84, 30);
        text(slide, clamp(page.title(), 28), MARGIN, 44, 700, 58, 28, true, theme.text(), TextAlign.LEFT);
        rect(slide, MARGIN + 2, 108, 48, 5, theme.primary());

        List<SlideBlock> blocks = page.blocks();
        boolean codeStyle = SlidePage.KIND_EXAMPLE.equals(page.kind());
        boolean practice = SlidePage.KIND_PRACTICE.equals(page.kind());
        if (blocks.size() >= 2) {
            return layoutBlocks(slide, blocks, codeStyle, practice, fixedVariant);
        }
        // 兼容旧格式：points 渲染
        List<String> points = page.points();
        if (points.isEmpty()) {
            return -1;
        }
        double top = 150;
        double bottom = 468;
        double rowH = Math.min(88, (bottom - top) / Math.max(points.size(), 1));
        double cardH = Math.min(rowH - 14, 62);
        double blockH = rowH * points.size();
        double blockTop = top + Math.max(0, (bottom - top - blockH) / 2);
        double fontSize = fontSizeFor(points);
        for (int i = 0; i < points.size(); i++) {
            double y = blockTop + i * rowH + (rowH - cardH) / 2 - 4;
            pointCard(slide, points.get(i), i + 1, MARGIN, y, 812, cardH, fontSize);
        }
        return -1;
    }

    /** 按块数选一种排布（fixedVariant >= 0 时沿用历史排版），卡片尺寸再决定字号；返回实际使用的 variant。 */
    private int layoutBlocks(XSLFSlide slide, List<SlideBlock> blocks, boolean codeStyle, boolean practice,
                             int fixedVariant) {
        int n = blocks.size();
        double left = MARGIN;
        double top = 150;
        double w = PAGE_W - MARGIN * 2;
        double h = 468 - top;
        double gap = 14;
        int variantCount = variantCountFor(n);
        int variant = fixedVariant >= 0 ? Math.min(fixedVariant, variantCount - 1)
                : ThreadLocalRandom.current().nextInt(variantCount);

        if (n == 2) {
            if (variant == 2) {
                // 上下平分：适合「先讲问题，再讲做法」的先后关系
                double cardH = (h - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, w, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left, top + cardH + gap, w, cardH, codeStyle, practice);
            } else if (variant == 4) {
                // 上大下小错位：主块通栏，次块右下对齐
                double topH = (h - gap) * 0.58;
                double botH = h - gap - topH;
                double botW = w * 0.86;
                blockCard(slide, blocks.get(0), left, top, w, topH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + (w - botW), top + topH + gap, botW, botH,
                        codeStyle, practice);
            } else {
                // 左右分栏：0 等比、1 左窄右宽、3 左宽右窄
                double ratio = switch (variant) {
                    case 1 -> 0.44;
                    case 3 -> 0.58;
                    default -> 0.5;
                };
                double cardW = (w - gap) * ratio;
                double restW = w - gap - cardW;
                blockCard(slide, blocks.get(0), left, top, cardW, h, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + cardW + gap, top, restW, h, codeStyle, practice);
            }
        } else if (n == 3) {
            if (variant == 0) {
                // 三行竖排
                double cardH = (h - gap * 2) / 3;
                for (int i = 0; i < 3; i++) {
                    blockCard(slide, blocks.get(i), left, top + i * (cardH + gap), w, cardH, codeStyle, practice);
                }
            } else if (variant == 1) {
                // 上通栏 + 下两列
                double topH = (h - gap) * 0.46;
                double botH = h - gap - topH;
                double cardW = (w - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, w, topH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left, top + topH + gap, cardW, botH, codeStyle, practice);
                blockCard(slide, blocks.get(2), left + cardW + gap, top + topH + gap, cardW, botH,
                        codeStyle, practice);
            } else if (variant == 2) {
                // 三列横排
                double cardW = (w - gap * 2) / 3;
                for (int i = 0; i < 3; i++) {
                    blockCard(slide, blocks.get(i), left + i * (cardW + gap), top, cardW, h, codeStyle, practice);
                }
            } else if (variant == 3) {
                // 上两列 + 下通栏
                double topH = (h - gap) * 0.54;
                double botH = h - gap - topH;
                double cardW = (w - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, cardW, topH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + cardW + gap, top, cardW, topH, codeStyle, practice);
                blockCard(slide, blocks.get(2), left, top + topH + gap, w, botH, codeStyle, practice);
            } else {
                // 左通栏 + 右两行
                double leftW = (w - gap) * 0.46;
                double rightW = w - gap - leftW;
                double cardH = (h - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, leftW, h, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + leftW + gap, top, rightW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(2), left + leftW + gap, top + cardH + gap, rightW, cardH,
                        codeStyle, practice);
            }
        } else if (n == 4) {
            if (variant == 0) {
                // 2×2 正方形布局
                double cardW = (w - gap) / 2;
                double cardH = (h - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + cardW + gap, top, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(2), left, top + cardH + gap, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(3), left + cardW + gap, top + cardH + gap, cardW, cardH,
                        codeStyle, practice);
            } else if (variant == 1) {
                // 一行四列横排
                double cardW = (w - gap * 3) / 4;
                for (int i = 0; i < 4; i++) {
                    blockCard(slide, blocks.get(i), left + i * (cardW + gap), top, cardW, h, codeStyle, practice);
                }
            } else if (variant == 2) {
                // 四行竖排
                double cardH = (h - gap * 3) / 4;
                for (int i = 0; i < 4; i++) {
                    blockCard(slide, blocks.get(i), left, top + i * (cardH + gap), w, cardH, codeStyle, practice);
                }
            } else {
                // 上通栏 + 下三列
                double topH = (h - gap) * 0.46;
                double botH = h - gap - topH;
                double cardW = (w - gap * 2) / 3;
                blockCard(slide, blocks.get(0), left, top, w, topH, codeStyle, practice);
                for (int i = 0; i < 3; i++) {
                    blockCard(slide, blocks.get(i + 1), left + i * (cardW + gap), top + topH + gap,
                            cardW, botH, codeStyle, practice);
                }
            }
        } else {
            if (variant == 0) {
                // 五块：2×2 + 底部通栏
                double zoneH = (h - gap * 2) * 0.66;
                double cardW = (w - gap) / 2;
                double cardH = (zoneH - gap) / 2;
                blockCard(slide, blocks.get(0), left, top, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(1), left + cardW + gap, top, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(2), left, top + cardH + gap, cardW, cardH, codeStyle, practice);
                blockCard(slide, blocks.get(3), left + cardW + gap, top + cardH + gap, cardW, cardH,
                        codeStyle, practice);
                blockCard(slide, blocks.get(4), left, top + zoneH + gap, w, h - zoneH - gap,
                        codeStyle, practice);
            } else {
                // 五块：五行竖排
                double cardH = (h - gap * 4) / 5;
                for (int i = 0; i < n; i++) {
                    blockCard(slide, blocks.get(i), left, top + i * (cardH + gap), w, cardH, codeStyle, practice);
                }
            }
        }
        return variant;
    }

    /** 每种块数可选的排布数量：越多越不容易看出重复。 */
    private int variantCountFor(int blocks) {
        return switch (blocks) {
            case 2 -> 5;
            case 3 -> 5;
            case 4 -> 4;
            default -> 2;
        };
    }

    /** 大块卡片：序号圆 + 块标题 + 详细说明（自动换行）+ 可选代码行；字号随卡片宽高自适应。 */
    private void blockCard(XSLFSlide slide, SlideBlock block, double x, double y,
                           double w, double h, boolean codeStyle, boolean practice) {
        XSLFAutoShape shadow = autoShape(slide, ShapeType.ROUND_RECT, x + 4, y + 5, w, h);
        shadow.setFillColor(theme.shadow());
        XSLFAutoShape card = autoShape(slide, ShapeType.ROUND_RECT, x, y, w, h);
        card.setFillColor(theme.card());
        card.setLineColor(theme.cardLine());
        card.setLineWidth(1);

        boolean narrow = w < 360;
        boolean shortCard = h < 130;
        double circleSize = shortCard ? 26 : (narrow ? 28 : 34);
        double padX = narrow ? 16 : 22;
        XSLFAutoShape circle = autoShape(slide, ShapeType.ELLIPSE, x + padX, y + (shortCard ? 12 : 20),
                circleSize, circleSize);
        if (practice || codeStyle) {
            circle.setFillColor(theme.primary());
            text(slide, "", x + padX, y + (shortCard ? 12 : 20), circleSize, circleSize, 12, true,
                    circleText(), TextAlign.CENTER);
        } else {
            circle.setFillColor(theme.primaryLight());
        }

        double textX = x + padX + circleSize + (narrow ? 10 : 14);
        double textW = w - (textX - x) - padX;
        double titleSize = narrow ? 13 : (shortCard ? 14 : 15);
        text(slide, clamp(block.title(), narrow ? 14 : 22), textX, y + (shortCard ? 12 : 18), textW,
                shortCard ? 24 : 30, titleSize, true, theme.primary(), TextAlign.LEFT);

        boolean withCode = block.hasCode();
        // 卡片越矮，字号和要点数越收敛，保证 80-120 字的说明也能塞下且不溢出
        boolean compact = h < 170;
        boolean tiny = h < 115;
        double detailTop = y + (compact ? 40 : 54);
        double detailSize = narrow ? 10.5 : (compact ? 11.5 : 13.5);
        List<String> bullets = block.bullets();
        int bulletCount = tiny ? 0 : Math.min(bullets.size(), compact ? 2 : 3);
        double bulletSize = compact ? 10 : 11.5;
        double bulletLine = bulletSize + (compact ? 6 : 9);
        double bulletH = bulletCount == 0 ? 0 : bulletCount * bulletLine + 4;
        double detailH = h - (detailTop - y) - (withCode ? 46 : 18) - bulletH;
        if (detailH > 12) {
            text(slide, block.detail().isEmpty() ? "" : clamp(block.detail(), narrow ? 140 : 240),
                    textX, detailTop, textW, detailH, detailSize, false, theme.text(), TextAlign.LEFT,
                    compact ? 118 : 128);
        }
        if (bulletCount > 0) {
            // 短要点贴在 detail 下方，用小圆点区分层级，让卡片里有多层信息
            double by = y + h - (withCode ? 46 : 18) - bulletH + 2;
            for (int i = 0; i < bulletCount; i++) {
                XSLFAutoShape dot = autoShape(slide, ShapeType.ELLIPSE, textX + 2, by + bulletLine / 2 - 3, 5, 5);
                dot.setFillColor(theme.primarySoft());
                text(slide, clamp(bullets.get(i), narrow ? 26 : 42), textX + 14, by, textW - 14, bulletLine,
                        bulletSize, false, theme.text(), TextAlign.LEFT);
                by += bulletLine;
            }
        }
        if (withCode) {
            double codeH = shortCard ? 24 : 30;
            double codeY = y + h - codeH - 12;
            XSLFAutoShape codeBox = autoShape(slide, ShapeType.ROUND_RECT, x + padX, codeY,
                    w - padX * 2, codeH);
            codeBox.setFillColor(theme.codeBg());
            text(slide, clamp(block.code(), narrow ? 34 : 52), x + padX + 12, codeY, w - padX * 2 - 24,
                    codeH, narrow ? 9 : 11, false, theme.codeText(), TextAlign.LEFT);
        }
    }

    /** 序号圆里的文字：亮色主题用白字，暗色主题用深色字保证对比。 */
    private Color circleText() {
        return theme.dark() ? theme.card() : Color.WHITE;
    }

    /** 旧格式单条要点卡片。 */
    private void pointCard(XSLFSlide slide, String point, int no, double x, double y,
                           double w, double h, double fontSize) {
        XSLFAutoShape shadow = autoShape(slide, ShapeType.ROUND_RECT, x + 3, y + 4, w, h);
        shadow.setFillColor(theme.shadow());
        XSLFAutoShape card = autoShape(slide, ShapeType.ROUND_RECT, x, y, w, h);
        card.setFillColor(theme.card());
        card.setLineColor(theme.cardLine());
        card.setLineWidth(1);
        double circleSize = Math.min(32, h - 14);
        double circleY = y + (h - circleSize) / 2;
        XSLFAutoShape circle = autoShape(slide, ShapeType.ELLIPSE, x + 20, circleY, circleSize, circleSize);
        circle.setFillColor(theme.primaryLight());
        text(slide, String.valueOf(no), x + 20, circleY, circleSize, circleSize, 12, true, theme.primary(),
                TextAlign.CENTER);
        text(slide, clamp(point, 60), x + 20 + circleSize + 16, y, w - circleSize - 52, h,
                fontSize, false, theme.text(), TextAlign.LEFT);
    }

    private void badge(XSLFSlide slide, String label, double x, double y, double w, double h) {
        XSLFAutoShape shape = autoShape(slide, ShapeType.ROUND_RECT, x, y, w, h);
        shape.setFillColor(theme.primaryLight());
        text(slide, label, x, y, w, h, 11, true, theme.primary(), TextAlign.CENTER);
    }

    private void footer(XSLFSlide slide, SlideDeck deck, int pageNo, int total) {
        String title = clamp(deck.title() == null ? "" : deck.title(), 26);
        text(slide, title, MARGIN, 496, 600, 22, 10, false, theme.muted(), TextAlign.LEFT);
        text(slide, pageNo + " / " + total, 828, 496, 60, 22, 10, false, theme.muted(), TextAlign.RIGHT);
        double trackW = PAGE_W - MARGIN * 2;
        double doneW = trackW * Math.max(0, Math.min(pageNo, total)) / Math.max(total, 1);
        rect(slide, MARGIN, 526, trackW, 3, theme.track());
        rect(slide, MARGIN, 526, doneW, 3, theme.primary());
    }

    private String kindLabel(String kind) {
        return switch (kind) {
            case SlidePage.KIND_EXAMPLE -> "示例";
            case SlidePage.KIND_PRACTICE -> "练习";
            case SlidePage.KIND_SUMMARY -> "总结";
            default -> "讲解";
        };
    }

    private double fontSizeFor(List<String> points) {
        int maxLength = points.stream().mapToInt(String::length).max().orElse(0);
        if (points.size() >= 6) {
            return 14;
        }
        if (maxLength <= 16) {
            return 17;
        }
        if (maxLength <= 26) {
            return 15;
        }
        if (maxLength <= 40) {
            return 14;
        }
        return 13;
    }

    private XSLFTextBox box(XSLFSlide slide, double x, double y, double w, double h) {
        XSLFTextBox textBox = slide.createTextBox();
        textBox.setAnchor(new Rectangle2D.Double(x, y, w, h));
        textBox.clearText();
        textBox.setLeftInset(0d);
        textBox.setRightInset(0d);
        textBox.setTopInset(0d);
        textBox.setBottomInset(0d);
        textBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
        return textBox;
    }

    private XSLFAutoShape autoShape(XSLFSlide slide, ShapeType type, double x, double y, double w, double h) {
        XSLFAutoShape shape = slide.createAutoShape();
        shape.setShapeType(type);
        shape.setAnchor(new Rectangle2D.Double(x, y, w, h));
        return shape;
    }

    private void rect(XSLFSlide slide, double x, double y, double w, double h, Color fill) {
        box(slide, x, y, w, h).setFillColor(fill);
    }

    private void text(XSLFSlide slide, String value, double x, double y, double w, double h,
                      double size, boolean bold, Color color, TextAlign align) {
        text(slide, value, x, y, w, h, size, bold, color, align, 100);
    }

    /** lineSpacing 为百分比行距（100 = 单倍行距，130 = 1.3 倍）。 */
    private void text(XSLFSlide slide, String value, double x, double y, double w, double h,
                      double size, boolean bold, Color color, TextAlign align, double lineSpacing) {
        XSLFTextBox textBox = box(slide, x, y, w, h);
        XSLFTextParagraph paragraph = textBox.addNewTextParagraph();
        paragraph.setTextAlign(align);
        paragraph.setLineSpacing(lineSpacing);
        XSLFTextRun run = paragraph.addNewTextRun();
        run.setText(value == null ? "" : value);
        run.setFontSize(size);
        run.setBold(bold);
        run.setFontColor(color);
        run.setFontFamily(FONT);
    }

    private String clamp(String value, int max) {
        String text = value == null ? "" : value.trim();
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
