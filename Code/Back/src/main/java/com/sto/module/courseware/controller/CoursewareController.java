package com.sto.module.courseware.controller;

import com.sto.common.api.ErrorCode;
import com.sto.common.api.Result;
import com.sto.common.exception.BusinessException;
import com.sto.module.courseware.dto.CoursewareImportResult;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareImportService;
import com.sto.module.courseware.service.CoursewareService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/coursewares")
@RequiredArgsConstructor
public class CoursewareController {

    private final CoursewareService coursewareService;
    private final SlideRenderService slideRenderService;
    private final CoursewareImportService importService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Courseware> upload(@RequestParam Long courseId,
                                     @RequestPart("file") MultipartFile file) {
        return Result.ok(coursewareService.upload(courseId, file));
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<CoursewareImportResult> importFromDir(
            @RequestParam(required = false) Long courseId) {
        return Result.ok(importService.importFromDirectory(courseId));
    }

    @GetMapping
    public Result<List<Courseware>> listByCourse(@RequestParam Long courseId) {
        return Result.ok(coursewareService.listByCourse(courseId));
    }

    @GetMapping("/{id}")
    public Result<Courseware> get(@PathVariable Long id) {
        return Result.ok(coursewareService.getRequired(id));
    }

    @GetMapping("/{id}/slides/{pageNo}")
    public ResponseEntity<Resource> slide(@PathVariable Long id, @PathVariable int pageNo) {
        coursewareService.getRequired(id);
        Path path = slideRenderService.slidePath(id, pageNo);
        if (!Files.exists(path)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "幻灯片不存在");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(new FileSystemResource(path));
    }
}
