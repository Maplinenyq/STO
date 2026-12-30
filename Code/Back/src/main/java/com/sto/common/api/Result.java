package com.sto.common.api;

import com.sto.common.i18n.AppLocale;

/**
 * 统一响应结构：code=0 表示成功。
 */
public record Result<T>(int code, String message, T data) {

    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "ok", data);
    }

    public static Result<Void> ok() {
        return new Result<>(0, "ok", null);
    }

    public static <T> Result<T> fail(int code, String message) {
        // 统一出口按请求语言转换错误消息，业务代码里的中文文案无需逐处改动
        return new Result<>(code, AppLocale.localizeMessage(message), null);
    }
}
