package com.sto.module.teacher.controller;

import com.sto.common.api.Result;
import com.sto.module.teacher.dto.TeacherPreferenceRequest;
import com.sto.module.teacher.dto.TeacherRequest;
import com.sto.module.teacher.entity.Teacher;
import com.sto.module.teacher.service.TeacherService;
import com.sto.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @GetMapping
    public Result<List<Teacher>> list(@RequestParam(required = false) String keyword,
                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(teacherService.list(keyword, "ADMIN".equals(loginUser.getRole())));
    }

    /** 当前用户选择的教师。 */
    @GetMapping("/preference")
    public Result<Teacher> preference(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(teacherService.getPreference(loginUser.getUserId()));
    }

    /** 选择 / 更换教师。 */
    @PutMapping("/preference")
    public Result<Teacher> setPreference(@RequestBody TeacherPreferenceRequest request,
                                         @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(teacherService.setPreference(loginUser.getUserId(), request.teacherId()));
    }

    @GetMapping("/{id}")
    public Result<Teacher> detail(@PathVariable Long id) {
        return Result.ok(teacherService.getRequired(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Teacher> create(@RequestBody TeacherRequest request) {
        return Result.ok(teacherService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Teacher> update(@PathVariable Long id, @RequestBody TeacherRequest request) {
        return Result.ok(teacherService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        teacherService.delete(id);
        return Result.ok(null);
    }
}
