package com.sto.module.course.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sto.common.api.Result;
import com.sto.module.course.dto.CourseCreateRequest;
import com.sto.module.course.entity.Course;
import com.sto.module.course.service.CourseService;
import com.sto.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public Result<List<Course>> list() {
        return Result.ok(courseService.listAll());
    }

    @GetMapping("/page")
    public Result<Page<Course>> page(@RequestParam(defaultValue = "1") long current,
                                     @RequestParam(defaultValue = "10") long size) {
        return Result.ok(courseService.pageOf(current, size));
    }

    @GetMapping("/{id}")
    public Result<Course> get(@PathVariable Long id) {
        return Result.ok(courseService.getRequired(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Course> create(@Valid @RequestBody CourseCreateRequest request,
                                 @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(courseService.create(request, loginUser.getUserId()));
    }
}
