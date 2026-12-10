package com.sto.module.auth.dto;

/**
 * 演示环境未接入真实短信服务，直接将验证码返回给前端展示。
 * 接入短信网关后应移除 code 字段。
 */
public record SmsCodeResponse(String code, int expireSeconds, int resendSeconds) {
}
