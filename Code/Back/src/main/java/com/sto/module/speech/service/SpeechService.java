package com.sto.module.speech.service;

import com.alibaba.dashscope.audio.asr.recognition.Recognition;
import com.alibaba.dashscope.audio.asr.recognition.RecognitionParam;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 语音识别：把上传的音频文件交给百炼 Paraformer 做非实时转写。
 */
@Slf4j
@Service
public class SpeechService {

    private static final Set<String> SUPPORTED_FORMATS =
            Set.of("wav", "mp3", "pcm", "opus", "aac", "amr", "m4a", "webm");

    private final String apiKey;
    private final String model;
    private final ObjectMapper objectMapper;

    public SpeechService(
            @Value("${spring.ai.dashscope.api-key:sk-not-configured}") String apiKey,
            @Value("${sto.ai.asr.model:paraformer-realtime-v2}") String model,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.model = model;
        this.objectMapper = objectMapper;
    }

    public String transcribe(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请上传音频文件");
        }
        String format = extension(file.getOriginalFilename());
        if (!SUPPORTED_FORMATS.contains(format)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持 wav/mp3/m4a/aac 等音频格式");
        }
        if (apiKey == null || apiKey.isBlank() || "sk-not-configured".equals(apiKey)) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "未配置 DashScope API Key");
        }

        Path temp = null;
        Recognition recognizer = new Recognition();
        try {
            temp = Files.createTempFile("sto-asr-", "." + format);
            file.transferTo(temp);
            RecognitionParam param = RecognitionParam.builder()
                    .apiKey(apiKey)
                    .model(model)
                    .format(format)
                    .sampleRate(16000)
                    .parameter("language_hints", new String[]{"zh", "en"})
                    .build();
            String text = recognizer.call(param, temp.toFile());
            return extractText(text);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("语音识别失败", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "语音识别失败，请稍后重试");
        } finally {
            try {
                recognizer.getDuplexApi().close(1000, "bye");
            } catch (Exception ignored) {
                // 连接可能已由 SDK 关闭
            }
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (Exception ignored) {
                    // 临时文件清理失败不影响识别结果
                }
            }
        }
    }

    private String extension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * SDK 返回的是包含中间结果的 JSON，按句子取最后一次结果再拼接。
     */
    private String extractText(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            JsonNode sentences = objectMapper.readTree(raw).path("sentences");
            if (sentences.isArray()) {
                Map<Integer, String> bySentence = new LinkedHashMap<>();
                for (JsonNode sentence : sentences) {
                    String text = sentence.path("text").asText("");
                    if (!text.isBlank()) {
                        bySentence.put(sentence.path("sentence_id").asInt(0), text);
                    }
                }
                return String.join("", bySentence.values()).trim();
            }
        } catch (Exception e) {
            log.warn("解析语音识别结果失败: {}", e.getMessage());
        }
        return raw.trim();
    }
}
