package com.sto.module.auth.service;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 短信验证码：验证码与发送频率均存 Redis。
 * 演示环境未接入短信网关，验证码由接口返回给前端展示。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    public static final String SCENE_REGISTER = "REGISTER";
    public static final String SCENE_RESET = "RESET";

    private static final String CODE_PREFIX = "auth:sms:code:";
    private static final String LIMIT_PREFIX = "auth:sms:limit:";
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration LIMIT_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;

    public boolean isSupportedScene(String scene) {
        return SCENE_REGISTER.equals(scene) || SCENE_RESET.equals(scene);
    }

    public String send(String scene, String phone) {
        String limitKey = LIMIT_PREFIX + scene + ":" + phone;
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(limitKey, "1", LIMIT_TTL);
            if (!Boolean.TRUE.equals(acquired)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码发送过于频繁，请 1 分钟后再试");
            }
            String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
            redisTemplate.opsForValue().set(CODE_PREFIX + scene + ":" + phone, code, CODE_TTL);
            return code;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("短信验证码写入 Redis 失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "验证码服务暂不可用，请稍后再试");
        }
    }

    public void verify(String scene, String phone, String code) {
        String key = CODE_PREFIX + scene + ":" + phone;
        String saved;
        try {
            saved = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("短信验证码读取 Redis 失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "验证码服务暂不可用，请稍后再试");
        }
        if (saved == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码已失效，请重新获取");
        }
        if (!saved.equals(code)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码错误");
        }
        try {
            redisTemplate.delete(key);
            redisTemplate.delete(LIMIT_PREFIX + scene + ":" + phone);
        } catch (Exception e) {
            log.warn("短信验证码清理 Redis 失败: {}", e.getMessage());
        }
    }
}
