package com.sto.module.course.dto;

import jakarta.validation.constraints.NotBlank;

public record CourseCreateRequest(
        @NotBlank(message = "课程名称不能为空") String name,
        String code,
        String description) {
}
