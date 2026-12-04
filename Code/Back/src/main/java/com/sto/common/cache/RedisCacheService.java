package com.sto.common.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 通用 Redis 缓存：JSON 序列化存取，Redis 异常时降级为直接查库，不影响主流程。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public <T> T get(String key, TypeReference<T> type) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return null;
            }
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("Redis 读取失败 {}: {}", key, e.getMessage());
            return null;
        }
    }

    public void put(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("Redis 写入失败 {}: {}", key, e.getMessage());
        }
    }

    public void evict(String... keys) {
        for (String key : keys) {
            try {
                redisTemplate.delete(key);
            } catch (Exception e) {
                log.warn("Redis 删除失败 {}: {}", key, e.getMessage());
            }
        }
    }
}
