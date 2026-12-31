package com.sto.module.courseware.generate;

import org.apache.poi.sl.usermodel.PictureData;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 预置背景资源：按主题与页面类型读取 resources/backgrounds 下的 1920×1080 图片。
 * 图片由 scripts/backgrounds/generate_backgrounds.py 离线生成；
 * 找不到素材时返回 null，由 PptxSlideWriter 回退到原有 Java2D 底纹绘制。
 */
@Component
public class SlideBackgroundProvider {

    /** 与 PptxSlideWriter.THEMES 的顺序一一对应。 */
    private static final List<String> THEME_KEYS = List.of(
            "mist-purple", "ocean-blue", "warm-sand",
            "deep-purple", "deep-blue", "deep-green");

    /** 返回 JPEG/PNG 字节；无素材或主题序号越界时返回 null。 */
    public byte[] load(int themeIndex, boolean cover) {
        if (themeIndex < 0 || themeIndex >= THEME_KEYS.size()) {
            return null;
        }
        String base = "backgrounds/" + THEME_KEYS.get(themeIndex) + (cover ? "-cover" : "-content");
        for (String suffix : List.of(".jpg", ".png")) {
            ClassPathResource resource = new ClassPathResource(base + suffix);
            if (!resource.exists()) {
                continue;
            }
            try (InputStream in = resource.getInputStream()) {
                return in.readAllBytes();
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    /** 按文件魔数判断 POI 嵌入类型，预置资源支持 JPEG 与 PNG。 */
    public static PictureData.PictureType pictureType(byte[] data) {
        if (data != null && data.length >= 3
                && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return PictureData.PictureType.JPEG;
        }
        return PictureData.PictureType.PNG;
    }
}
