package com.sto.module.courseware.controller;

import com.sto.common.api.ErrorCode;
import com.sto.common.api.Result;
import com.sto.common.exception.BusinessException;
import com.sto.module.courseware.dto.CoursewareFolderRequest;
import com.sto.module.courseware.dto.CoursewareFolderUpdateRequest;
import com.sto.module.courseware.dto.CoursewareImportResult;
import com.sto.module.courseware.dto.CoursewareMoveRequest;
import com.sto.module.courseware.dto.CoursewarePinRequest;
import com.sto.module.courseware.dto.CoursewareRenameRequest;
import com.sto.module.courseware.dto.CoursewareSearchResult;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareFolderService;
import com.sto.module.courseware.service.CoursewareImportService;
import com.sto.module.courseware.service.CoursewareSearchService;
import com.sto.module.courseware.service.CoursewareService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final CoursewareFolderService folderService;
    private final CoursewareSearchService searchService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Courseware> upload(@RequestParam Long courseId,
                                     @RequestParam(required = false) Long folderId,
                                     @RequestPart("file") MultipartFile file) {
        return Result.ok(coursewareService.upload(courseId, file, folderId));
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<CoursewareImportResult> importFromDir(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long folderId) {
        return Result.ok(importService.importFromDirectory(courseId, folderId));
    }

    @GetMapping("/folders")
    public Result<List<CoursewareFolder>> listFolders(@RequestParam Long courseId,
                                                      @RequestParam(required = false) Long parentId) {
        return Result.ok(folderService.listByParent(courseId, parentId));
    }

    @GetMapping("/folders/all")
    public Result<List<CoursewareFolder>> listAllFolders(@RequestParam Long courseId) {
        return Result.ok(folderService.listAll(courseId));
    }

    @PostMapping("/folders")
    public Result<CoursewareFolder> createFolder(@RequestBody CoursewareFolderRequest request) {
        return Result.ok(folderService.create(request.courseId(), request.parentId(), request.name()));
    }

    @PutMapping("/folders/{id}")
    public Result<CoursewareFolder> updateFolder(@PathVariable Long id,
                                                 @RequestBody CoursewareFolderUpdateRequest request) {
        return Result.ok(folderService.update(id, request.name(), request.pinned()));
    }

    @DeleteMapping("/folders/{id}")
    public Result<Void> deleteFolder(@PathVariable Long id) {
        folderService.delete(id);
        return Result.ok(null);
    }

    @GetMapping("/search")
    public Result<CoursewareSearchResult> search(@RequestParam Long courseId,
                                                 @RequestParam(required = false) String q,
                                                 @RequestParam(required = false) Long folderId,
                                                 @RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "20") long size) {
        return Result.ok(searchService.search(q, courseId, folderId, current, size));
    }

    @GetMapping
    public Result<List<Courseware>> listByCourse(@RequestParam Long courseId,
                                                 @RequestParam(required = false) Long folderId) {
        return Result.ok(coursewareService.listByFolder(courseId, folderId));
    }

    @GetMapping("/{id}")
    public Result<Courseware> get(@PathVariable Long id) {
        return Result.ok(coursewareService.getRequired(id));
    }

    @PutMapping("/{id}/rename")
    public Result<Courseware> rename(@PathVariable Long id,
                                     @RequestBody CoursewareRenameRequest request) {
        return Result.ok(coursewareService.rename(id, request.name()));
    }

    @PutMapping("/{id}/pin")
    public Result<Courseware> pin(@PathVariable Long id,
                                  @RequestBody CoursewarePinRequest request) {
        return Result.ok(coursewareService.pin(id, Boolean.TRUE.equals(request.pinned())));
    }

    @PutMapping("/{id}/move")
    public Result<Courseware> move(@PathVariable Long id,
                                   @RequestBody CoursewareMoveRequest request) {
        return Result.ok(coursewareService.move(id, request.folderId()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        coursewareService.delete(id);
        return Result.ok(null);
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
