package com.sto.common.api;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    SUCCESS(0, "成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有操作权限"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务内部错误"),

    FILE_TYPE_NOT_SUPPORTED(1001, "仅支持 pptx 与 pdf 课件"),
    FILE_TOO_LARGE(1002, "课件大小超出限制"),
    EMPTY_DOCUMENT(1003, "课件中没有可解析的文本"),
    EMBEDDING_FAILED(1004, "向量化失败"),
    RETRIEVAL_FAILED(1005, "检索失败");

    private final int code;
    private final String message;
}
