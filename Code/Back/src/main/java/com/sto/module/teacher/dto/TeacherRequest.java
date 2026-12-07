package com.sto.module.teacher.dto;

/**
 * 新建 / 编辑教师请求。
 */
public record TeacherRequest(String name,
                             String subject,
                             String avatarUrl,
                             String modelType,
                             String live2dModel,
                             String greeting,
                             String tags,
                             Integer sortOrder,
                             Boolean enabled) {
}
