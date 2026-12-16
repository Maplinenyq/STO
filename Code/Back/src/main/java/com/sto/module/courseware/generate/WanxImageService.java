package com.sto.module.courseware.generate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * 通义万相文生图：与 DashScope Key 通用，异步任务（创建 → 轮询 → 下载）。
 * 任一环节失败都返回 null，调用方降级为纯排版，绝不阻塞课件生成主流程。
 */
@Slf4j
@Service
public class WanxImageService {

    private static final String CREATE_URL =
            "https://dashscope.aliyuncs.com/api/v1/services/aigc/text2image/image-synthesis";
    private static final String TASK_URL = "https://dashscope.aliyuncs.com/api/v1/tasks/";

    private final HttpClient http;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final boolean enabled;

    public WanxImageService(ObjectMapper objectMapper,
                            @Value("${spring.ai.dashscope.api-key:sk-not-configured}") String apiKey,
                            @Value("${sto.ai.wanx.model:wanx2.1-t2i-turbo}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.enabled = apiKey != null && !apiKey.isBlank() && !"sk-not-configured".equals(apiKey);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** 生成一张图，返回 PNG 字节；失败/超时/未配置返回 null。限流时自动重试，整体上限约 100 秒。 */
    public byte[] generate(String prompt) {
        if (!enabled || prompt == null || prompt.isBlank()) {
            return null;
        }
        try {
            String taskId = null;
            for (int attempt = 1; attempt <= 3 && taskId == null; attempt++) {
                if (attempt > 1) {
                    Thread.sleep(8000);
                }
                taskId = createTask(prompt);
            }
            if (taskId == null) {
                return null;
            }
            String url = pollTask(taskId);
            if (url == null) {
                return null;
            }
            return download(url);
        } catch (Exception e) {
            log.warn("通义万相生图失败: {}", e.getMessage());
            return null;
        }
    }

    private String createTask(String prompt) throws Exception {
        Map<String, Object> body = Map.of(
                "model", model,
                "input", Map.of("prompt", prompt),
                "parameters", Map.of("size", "1024*1024", "n", 1));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(CREATE_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("X-DashScope-Async", "enable")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> resp = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            log.warn("万相任务创建失败 status={} body={}", resp.statusCode(), abbreviate(resp.body()));
            return null;
        }
        JsonNode output = objectMapper.readTree(resp.body()).path("output");
        String taskId = output.path("task_id").asText("");
        return taskId.isBlank() ? null : taskId;
    }

    private String pollTask(String taskId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(TASK_URL + taskId))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + apiKey)
                .GET()
                .build();
        for (int i = 0; i < 25; i++) {
            Thread.sleep(3000);
            HttpResponse<String> resp = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                return null;
            }
            JsonNode output = objectMapper.readTree(resp.body()).path("output");
            String status = output.path("task_status").asText("");
            if ("SUCCEEDED".equals(status)) {
                JsonNode url = output.path("results").path(0).path("url");
                return url.isMissingNode() ? null : url.asText();
            }
            if ("FAILED".equals(status) || "CANCELED".equals(status) || "UNKNOWN".equals(status)) {
                log.warn("万相任务失败 task={} status={}", taskId, status);
                return null;
            }
        }
        log.warn("万相任务轮询超时 task={}", taskId);
        return null;
    }

    private byte[] download(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        HttpResponse<byte[]> resp = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() != 200 || resp.body() == null || resp.body().length < 1024) {
            return null;
        }
        return resp.body();
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 300 ? text : text.substring(0, 300);
    }
}
