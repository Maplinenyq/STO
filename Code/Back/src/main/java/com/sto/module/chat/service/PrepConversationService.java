package com.sto.module.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.module.chat.dto.PrepConversationDetail;
import com.sto.module.chat.dto.PrepConversationDto;
import com.sto.module.chat.dto.PrepMessageDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 备课引导的对话记忆：会话元信息 + 消息列表都放在 Redis，
 * 并按用户维护一个按更新时间排序的会话索引，供首页「历史对话」使用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrepConversationService {

    private static final String CONV_KEY = "sto:prep:conv:";
    private static final String MSG_KEY = "sto:prep:msgs:";
    private static final String USER_KEY = "sto:prep:user:";
    private static final Duration TTL = Duration.ofDays(30);
    private static final int TITLE_MAX = 30;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private record Meta(String conversationId, Long userId, String title, String topic,
                        Long coursewareId, Long teacherId, String scene,
                        Instant createdAt, Instant updatedAt) {
    }

    private record StoredMessage(String role, String content, Instant createdAt,
                                 List<String> suggestions, Integer skills, Integer knowledge,
                                 Integer durationSeconds) {
    }

    public void append(String conversationId, Long userId, String title, String topic,
                       String role, String content) {
        append(conversationId, userId, title, topic, role, content, null);
    }

    public void append(String conversationId, Long userId, String title, String topic,
                       String role, String content, List<String> suggestions) {
        append(conversationId, userId, title, topic, role, content, suggestions, 0, 0);
    }

    /**
     * skills / knowledge 为这一轮的技能与知识库调用次数，随消息一起存，
     * 这样从历史对话回放时每条气泡仍能显示当时的调用次数。
     */
    public void append(String conversationId, Long userId, String title, String topic,
                       String role, String content, List<String> suggestions,
                       int skills, int knowledge) {
        try {
            Instant now = Instant.now();
            Meta meta = readMeta(conversationId);
            if (meta == null) {
                meta = new Meta(conversationId, userId, fallbackTitle(title, topic), topic,
                        null, null, null, now, now);
            } else {
                String nextTitle = (title != null && !title.isBlank()) ? title.trim() : meta.title();
                meta = new Meta(meta.conversationId(), meta.userId(), nextTitle, meta.topic(),
                        meta.coursewareId(), meta.teacherId(), meta.scene(), meta.createdAt(), now);
            }
            writeJson(CONV_KEY + conversationId, meta);
            redisTemplate.opsForList().rightPush(MSG_KEY + conversationId,
                    objectMapper.writeValueAsString(new StoredMessage(role, content, now, suggestions,
                            skills, knowledge, 0)));
            redisTemplate.expire(MSG_KEY + conversationId, TTL);
            redisTemplate.opsForZSet().add(USER_KEY + userId, conversationId, now.toEpochMilli());
            redisTemplate.expire(USER_KEY + userId, TTL);
        } catch (Exception e) {
            log.warn("备课会话写入 Redis 失败 {}: {}", conversationId, e.getMessage());
        }
    }

    /**
     * 取最近 N 条消息，按时间正序返回，可直接作为提示词历史。
     */
    public List<Message> recent(String conversationId, int limit) {
        try {
            List<String> values = redisTemplate.opsForList().range(MSG_KEY + conversationId, -limit, -1);
            if (values == null || values.isEmpty()) {
                return List.of();
            }
            List<Message> messages = new ArrayList<>(values.size());
            for (String value : values) {
                StoredMessage stored = objectMapper.readValue(value, StoredMessage.class);
                if ("user".equals(stored.role())) {
                    messages.add(new UserMessage(stored.content()));
                } else if ("assistant".equals(stored.role())) {
                    messages.add(new AssistantMessage(stored.content()));
                }
            }
            return messages;
        } catch (Exception e) {
            log.warn("备课会话读取 Redis 失败 {}: {}", conversationId, e.getMessage());
            return List.of();
        }
    }

    public List<PrepConversationDto> list(Long userId) {
        try {
            Set<String> ids = redisTemplate.opsForZSet().reverseRange(USER_KEY + userId, 0, 49);
            if (ids == null || ids.isEmpty()) {
                return List.of();
            }
            List<PrepConversationDto> result = new ArrayList<>(ids.size());
            for (String id : ids) {
                Meta meta = readMeta(id);
                if (meta == null) {
                    continue;
                }
                result.add(new PrepConversationDto(meta.conversationId(), meta.title(),
                        meta.topic(), meta.updatedAt().toEpochMilli()));
            }
            return result;
        } catch (Exception e) {
            log.warn("备课历史列表读取失败: {}", e.getMessage());
            return List.of();
        }
    }

    public PrepConversationDetail detail(String conversationId, Long userId) {
        Meta meta = readMeta(conversationId);
        if (meta == null || !userId.equals(meta.userId())) {
            return null;
        }
        return new PrepConversationDetail(meta.conversationId(), meta.title(), meta.topic(),
                meta.coursewareId(), meta.teacherId(), meta.scene(), messages(conversationId));
    }

    /**
     * 把课件 / 场景绑定到会话：只更新传入的字段，未传的保持原值。
     * 会话还不存在时（搜索场景点卡片）按传入标题创建。
     */
    public void bindContext(String conversationId, Long userId, Long coursewareId, Long teacherId,
                            String scene, String title, String topic) {
        try {
            Meta meta = readMeta(conversationId);
            Instant now = Instant.now();
            if (meta == null) {
                if (coursewareId == null && teacherId == null && (scene == null || scene.isBlank())) {
                    return;
                }
                meta = new Meta(conversationId, userId, fallbackTitle(title, topic), topic,
                        coursewareId, teacherId, scene, now, now);
            } else {
                if (!userId.equals(meta.userId())) {
                    return;
                }
                meta = new Meta(meta.conversationId(), meta.userId(), meta.title(), meta.topic(),
                        coursewareId != null ? coursewareId : meta.coursewareId(),
                        teacherId != null ? teacherId : meta.teacherId(),
                        (scene != null && !scene.isBlank()) ? scene : meta.scene(),
                        meta.createdAt(), now);
            }
            writeJson(CONV_KEY + conversationId, meta);
            redisTemplate.opsForZSet().add(USER_KEY + userId, conversationId, now.toEpochMilli());
            redisTemplate.expire(USER_KEY + userId, TTL);
        } catch (Exception e) {
            log.warn("备课会话绑定课件失败 {}: {}", conversationId, e.getMessage());
        }
    }

    private List<PrepMessageDto> messages(String conversationId) {
        try {
            List<String> values = redisTemplate.opsForList().range(MSG_KEY + conversationId, 0, -1);
            if (values == null || values.isEmpty()) {
                return List.of();
            }
            List<PrepMessageDto> messages = new ArrayList<>(values.size());
            for (String value : values) {
                StoredMessage stored = objectMapper.readValue(value, StoredMessage.class);
                messages.add(new PrepMessageDto(stored.role(), stored.content(),
                        stored.createdAt().toEpochMilli(), stored.suggestions(),
                        stored.skills() == null ? 0 : stored.skills(),
                        stored.knowledge() == null ? 0 : stored.knowledge(),
                        stored.durationSeconds() == null ? 0 : stored.durationSeconds()));
            }
            return messages;
        } catch (Exception e) {
            log.warn("备课消息读取失败 {}: {}", conversationId, e.getMessage());
            return List.of();
        }
    }

    public boolean rename(String conversationId, Long userId, String title) {
        Meta meta = readMeta(conversationId);
        if (meta == null || !userId.equals(meta.userId())) {
            return false;
        }
        try {
            Meta updated = new Meta(meta.conversationId(), meta.userId(), title.trim(), meta.topic(),
                    meta.coursewareId(), meta.teacherId(), meta.scene(), meta.createdAt(), Instant.now());
            writeJson(CONV_KEY + conversationId, updated);
            redisTemplate.expire(CONV_KEY + conversationId, TTL);
            redisTemplate.opsForZSet().add(USER_KEY + userId, conversationId, Instant.now().toEpochMilli());
            return true;
        } catch (Exception e) {
            log.warn("备课会话重命名失败 {}: {}", conversationId, e.getMessage());
            return false;
        }
    }

    public boolean delete(String conversationId, Long userId) {
        Meta meta = readMeta(conversationId);
        if (meta == null || !userId.equals(meta.userId())) {
            return false;
        }
        try {
            redisTemplate.delete(List.of(CONV_KEY + conversationId, MSG_KEY + conversationId));
            redisTemplate.opsForZSet().remove(USER_KEY + userId, conversationId);
            return true;
        } catch (Exception e) {
            log.warn("备课会话删除失败 {}: {}", conversationId, e.getMessage());
            return false;
        }
    }

    /**
     * 生成课件完成后补记这一轮的工具调用次数与耗时：
     * 生成发生在流式回答之后，只有回写到 Redis，历史对话回放才能看到真实统计。
     */
    public void addStats(String conversationId, Long userId, int skills, int seconds) {
        Meta meta = readMeta(conversationId);
        if (meta == null || !userId.equals(meta.userId())) {
            return;
        }
        try {
            String key = MSG_KEY + conversationId;
            Long size = redisTemplate.opsForList().size(key);
            if (size == null || size == 0) {
                return;
            }
            int scan = (int) Math.min(size, 6L);
            for (int i = 1; i <= scan; i++) {
                String value = redisTemplate.opsForList().index(key, -i);
                if (value == null) {
                    continue;
                }
                StoredMessage message = objectMapper.readValue(value, StoredMessage.class);
                if (!"assistant".equals(message.role())) {
                    continue;
                }
                StoredMessage updated = getUpdated(skills, seconds, message);
                redisTemplate.opsForList().set(key, size - i, objectMapper.writeValueAsString(updated));
                return;
            }
        } catch (Exception e) {
            log.warn("补记备课消息统计失败 {}: {}", conversationId, e.getMessage());
        }
    }

    private static @NonNull StoredMessage getUpdated(int skills, int seconds, StoredMessage message) {
        int totalSkills = (message.skills() == null ? 0 : message.skills()) + Math.max(0, skills);
        int totalSeconds = Math.max(seconds,
                message.durationSeconds() == null ? 0 : message.durationSeconds());
        return new StoredMessage(message.role(), message.content(),
                message.createdAt(), message.suggestions(), totalSkills,
                message.knowledge() == null ? 0 : message.knowledge(), totalSeconds);
    }

    /**
     * 撤回最近的若干条消息（一般是一问一答两条）。
     */
    public void rollback(String conversationId, Long userId, int count) {
        Meta meta = readMeta(conversationId);
        if (meta == null || !userId.equals(meta.userId())) {
            return;
        }
        try {
            for (int i = 0; i < count; i++) {
                redisTemplate.opsForList().rightPop(MSG_KEY + conversationId);
            }
            Meta updated = new Meta(meta.conversationId(), meta.userId(), meta.title(), meta.topic(),
                    meta.coursewareId(), meta.teacherId(), meta.scene(), meta.createdAt(), Instant.now());
            writeJson(CONV_KEY + conversationId, updated);
            redisTemplate.opsForZSet().add(USER_KEY + userId, conversationId, Instant.now().toEpochMilli());
        } catch (Exception e) {
            log.warn("备课会话撤回失败 {}: {}", conversationId, e.getMessage());
        }
    }

    private Meta readMeta(String conversationId) {
        try {
            String json = redisTemplate.opsForValue().get(CONV_KEY + conversationId);
            return json == null || json.isBlank() ? null : objectMapper.readValue(json, Meta.class);
        } catch (Exception e) {
            log.warn("备课会话元信息读取失败 {}: {}", conversationId, e.getMessage());
            return null;
        }
    }

    private void writeJson(String key, Object value) throws Exception {
        redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), TTL);
    }

    private String fallbackTitle(String title, String topic) {
        String candidate = (title != null && !title.isBlank()) ? title.trim() : (topic == null ? "未命名备课" : topic.trim());
        return candidate.length() > TITLE_MAX ? candidate.substring(0, TITLE_MAX) : candidate;
    }
}
