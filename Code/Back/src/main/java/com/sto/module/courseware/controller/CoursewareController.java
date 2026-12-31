package com.sto.module.courseware.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sto.common.api.ErrorCode;import com.sto.common.api.Result;
import com.sto.common.exception.BusinessException;
import com.sto.module.courseware.dto.CoursewareFolderRequest;
import com.sto.module.courseware.dto.CoursewareFolderUpdateRequest;
import com.sto.module.courseware.dto.CoursewareGenerateRequest;
import com.sto.module.courseware.dto.CoursewareImportResult;
import com.sto.module.courseware.dto.CoursewareMoveRequest;
import com.sto.module.courseware.dto.CoursewarePinRequest;
import com.sto.module.courseware.dto.CoursewarePrepStatus;
import com.sto.module.courseware.dto.CoursewareRenameRequest;
import com.sto.module.courseware.dto.CoursewareSearchResult;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.generate.CoursewareGenerateService;
import com.sto.module.courseware.lecture.LectureFlow;
import com.sto.module.courseware.lecture.LectureFlowService;
import com.sto.module.courseware.render.SlideRenderService;
import com.sto.module.courseware.service.CoursewareFolderService;
import com.sto.module.courseware.service.CoursewareFavoriteService;
import com.sto.module.courseware.service.CoursewareImportService;
import com.sto.module.courseware.service.CoursewareSearchService;
import com.sto.module.courseware.service.CoursewareService;
import com.sto.module.chat.service.PrepConversationService;
import com.sto.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coursewares")
@RequiredArgsConstructor
public class CoursewareController {

    private final CoursewareService coursewareService;
    private final SlideRenderService slideRenderService;
    private final CoursewareImportService importService;
    private final CoursewareFolderService folderService;
    private final CoursewareSearchService searchService;
    private final CoursewareFavoriteService favoriteService;
    private final CoursewareGenerateService generateService;
    private final LectureFlowService lectureFlowService;
    private final PrepConversationService prepConversationService;
    private final ObjectMapper objectMapper;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Courseware> upload(@RequestParam Long courseId,
                                     @RequestParam(required = false) Long folderId,
                                     @RequestPart("file") MultipartFile file,
                                     @AuthenticationPrincipal LoginUser loginUser) {
        Courseware courseware = coursewareService.upload(courseId, file, folderId);
        // 学生也能上传：上传后自动加入自己的收藏（落到当前个人文件夹），保证「我的课程」里能看到
        favoriteService.add(loginUser.getUserId(), courseware.getId(), folderId);
        return Result.ok(courseware);
    }

    /**
     * AI 生成课件：同步生成 pptx 并建好课件记录，页图由既有解析管线异步渲染。
     */
    @PostMapping("/generate")
    public Result<Courseware> generate(@RequestBody CoursewareGenerateRequest request,
                                       @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(generateService.generate(loginUser.getUserId(), request));
    }

    @GetMapping("/recommend")
    public Result<List<Courseware>> recommend(@RequestParam(defaultValue = "6") int size) {
        return Result.ok(coursewareService.recommend(size));
    }

    @GetMapping("/favorites")
    public Result<List<Courseware>> favorites(@AuthenticationPrincipal LoginUser loginUser,
                                              @RequestParam(required = false) Long folderId) {
        return Result.ok(favoriteService.listCourseware(loginUser.getUserId(), folderId));
    }

    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable Long id, @AuthenticationPrincipal LoginUser loginUser) {
        coursewareService.getRequired(id);
        favoriteService.add(loginUser.getUserId(), id, null);
        return Result.ok(null);
    }

    @DeleteMapping("/{id}/favorite")
    public Result<Void> unfavorite(@PathVariable Long id, @AuthenticationPrincipal LoginUser loginUser) {
        favoriteService.remove(loginUser.getUserId(), id);
        return Result.ok(null);
    }

    @PutMapping("/{id}/favorite/folder")
    public Result<Void> moveFavorite(@PathVariable Long id,
                                     @RequestBody CoursewareMoveRequest request,
                                     @AuthenticationPrincipal LoginUser loginUser) {
        favoriteService.moveFolder(loginUser.getUserId(), id, request.folderId());
        return Result.ok(null);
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
                                                      @RequestParam(required = false) Long parentId,
                                                      @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(folderService.listByParent(courseId, parentId, loginUser.getUserId(), isAdmin(loginUser)));
    }

    @GetMapping("/folders/all")
    public Result<List<CoursewareFolder>> listAllFolders(@RequestParam Long courseId,
                                                         @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(folderService.listAll(courseId, loginUser.getUserId(), isAdmin(loginUser)));
    }

    @PostMapping("/folders")
    public Result<CoursewareFolder> createFolder(@RequestBody CoursewareFolderRequest request,
                                                 @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(folderService.create(request.courseId(), request.parentId(), request.name(),
                loginUser.getUserId(), isAdmin(loginUser)));
    }

    @PutMapping("/folders/{id}")
    public Result<CoursewareFolder> updateFolder(@PathVariable Long id,
                                                 @RequestBody CoursewareFolderUpdateRequest request,
                                                 @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(folderService.update(id, request.name(), request.pinned(),
                loginUser.getUserId(), isAdmin(loginUser)));
    }

    @DeleteMapping("/folders/{id}")
    public Result<Void> deleteFolder(@PathVariable Long id, @AuthenticationPrincipal LoginUser loginUser) {
        folderService.delete(id, loginUser.getUserId(), isAdmin(loginUser));
        return Result.ok(null);
    }

    private boolean isAdmin(LoginUser loginUser) {
        return !"STUDENT".equals(loginUser.getRole());
    }

    @GetMapping("/search")
    public Result<CoursewareSearchResult> search(@RequestParam(required = false) Long courseId,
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
        return Result.ok(coursewareService.getDetail(id));
    }

    @PutMapping("/{id}/rename")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Courseware> rename(@PathVariable Long id,
                                     @RequestBody CoursewareRenameRequest request) {
        return Result.ok(coursewareService.rename(id, request.name()));
    }

    @PutMapping("/{id}/pin")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Courseware> pin(@PathVariable Long id,
                                  @RequestBody CoursewarePinRequest request) {
        return Result.ok(coursewareService.pin(id, Boolean.TRUE.equals(request.pinned())));
    }

    @PutMapping("/{id}/move")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Courseware> move(@PathVariable Long id,
                                   @RequestBody CoursewareMoveRequest request) {
        return Result.ok(coursewareService.move(id, request.folderId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        coursewareService.delete(id);
        return Result.ok(null);
    }

    /** 打开课件预览弹窗时上报一次浏览，返回最新浏览次数。 */
    @PostMapping("/{id}/view")
    public Result<Integer> recordView(@PathVariable Long id) {
        return Result.ok(coursewareService.recordView(id));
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

    /** 按学生的修改要求重写单页（仅 AI 生成课件支持）。 */
    @PostMapping("/{id}/slides/{pageNo}/edit")
    public Result<Void> editSlide(@PathVariable Long id, @PathVariable int pageNo,
                                 @RequestBody Map<String, String> body) {
        generateService.editSlide(id, pageNo, body == null ? null : body.get("instruction"));
        return Result.ok(null);
    }

    /** 在当前页之后新增一页相关内容（仅 AI 生成课件支持）。 */
    @PostMapping("/{id}/slides/{pageNo}/insert")
    public Result<Void> insertSlide(@PathVariable Long id, @PathVariable int pageNo,
                                    @RequestBody Map<String, String> body) {
        generateService.insertSlide(id, pageNo, body == null ? null : body.get("hint"));
        return Result.ok(null);
    }

    /** 删除单页并重排页码（仅 AI 生成课件支持）。 */
    @DeleteMapping("/{id}/slides/{pageNo}")
    public Result<Void> deleteSlide(@PathVariable Long id, @PathVariable int pageNo) {
        generateService.deleteSlide(id, pageNo);
        return Result.ok(null);
    }

    /** 右侧讲稿栏用：返回 AI 生成课件的每页标题；导入类课件没有清单时返回空数组。 */
    @GetMapping("/{id}/outline")
    public Result<List<Map<String, Object>>> outline(@PathVariable Long id) throws IOException {
        coursewareService.getRequired(id);
        Path file = slideRenderService.outlinePath(id);
        if (!Files.exists(file)) {
            return Result.ok(List.of());
        }
        List<Map<String, Object>> pages = objectMapper.readValue(file.toFile(), new TypeReference<>() {
        });
        return Result.ok(pages);
    }

    /** 课堂流程编排：按页返回聚光节点与讲稿节点，第一版直接用 deck.json 的逐页 note。 */
    @GetMapping("/{id}/lecture")
    public Result<LectureFlow> lecture(@PathVariable Long id) {
        coursewareService.getRequired(id);
        return Result.ok(lectureFlowService.getFlow(id));
    }

    /** 学生确认「开始解析课件」后执行解析：按 deck 的逐页 note 构建课堂流程。 */
    @PostMapping("/{id}/lecture/prepare")
    public Result<LectureFlow> prepareLecture(@PathVariable Long id) {
        coursewareService.getRequired(id);
        return Result.ok(lectureFlowService.prepare(id));
    }

    /** 课件预览弹窗：是否已解析完成，以及当前用户可回到的所属课堂会话。 */
    @GetMapping("/{id}/prep-status")
    public Result<CoursewarePrepStatus> prepStatus(@PathVariable Long id,
                                                   @AuthenticationPrincipal LoginUser loginUser) {
        Courseware courseware = coursewareService.getRequired(id);
        // 只有学生确认开始解析并真正生成了聚光 / 讲稿流程，才标记为已解析
        boolean parsed = lectureFlowService.isPrepared(id);
        String conversationId = prepConversationService.ownedConversationId(loginUser.getUserId(), id);
        return Result.ok(new CoursewarePrepStatus(id, parsed, conversationId));
    }
}
