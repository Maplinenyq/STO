package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.sto.common.api.ErrorCode;
import com.sto.common.cache.RedisCacheService;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareFolder;
import com.sto.module.courseware.entity.CoursewareStatus;
import com.sto.module.courseware.mapper.CoursewareMapper;
import com.sto.module.courseware.mq.CoursewareParseMessage;
import com.sto.module.courseware.mq.CoursewareParseProducer;
import com.sto.module.courseware.render.SlideRenderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CoursewareService extends ServiceImpl<CoursewareMapper, Courseware> {

    private static final Set<String> SUPPORTED_TYPES = Set.of("pptx", "pdf");
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;
    /** 课件详情缓存：预览、详情查询走缓存，任何写操作后失效。 */
    private static final String DETAIL_KEY = "sto:courseware:detail:";
    private static final Duration DETAIL_TTL = Duration.ofMinutes(5);

    private final RedisCacheService cache;
    private final CourseMapper courseMapper;
    private final FileStorageService storageService;
    private final CoursewareParseProducer producer;
    private final CoursewareSearchService searchService;
    private final SlideRenderService slideRenderService;
    private final CoursewareFolderService folderService;
    private final CoursewareTitleService titleService;

    public Courseware upload(Long courseId, MultipartFile file, Long folderId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = StringUtils.getFilenameExtension(originalName);
        extension = extension == null ? "" : extension.toLowerCase();
        if (!SUPPORTED_TYPES.contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }

        String relativePath = storageService.save(courseId, file);
        Courseware courseware = new Courseware();
        courseware.setCourseId(courseId);
        courseware.setFolderId(folderId);
        courseware.setFileName(originalName);
        courseware.setFilePath(relativePath);
        courseware.setFileType(extension);
        courseware.setFileSize(file.getSize());
        courseware.setStatus(CoursewareStatus.PENDING);
        courseware.setChunkCount(0);
        courseware.setSlideCount(0);
        save(courseware);
        searchService.index(courseware);

        producer.send(new CoursewareParseMessage(courseware.getId(), relativePath, extension));
        return courseware;
    }

    public List<Courseware> listByFolder(Long courseId, Long folderId) {
        List<Courseware> coursewares = list(Wrappers.<Courseware>lambdaQuery()
                .eq(Courseware::getCourseId, courseId)
                .isNull(folderId == null, Courseware::getFolderId)
                .eq(folderId != null, Courseware::getFolderId, folderId)
                .orderByDesc(Courseware::getPinned)
                .orderByDesc(Courseware::getId));
        titleService.enrich(coursewares);
        return coursewares;
    }

    /** 首页推荐：随机抽取已生成页图的课件（LIMIT 参数为内部计算后的整数，无注入风险）。 */
    public List<Courseware> recommend(int size) {
        int limit = Math.min(Math.max(size, 1), 50);
        List<Courseware> coursewares = list(Wrappers.<Courseware>lambdaQuery()
                .eq(Courseware::getStatus, "READY")
                .gt(Courseware::getSlideCount, 0)
                .last("ORDER BY RAND() LIMIT " + limit));
        titleService.enrich(coursewares);
        return coursewares;
    }

    public Courseware getRequired(Long id) {
        Courseware courseware = getById(id);
        if (courseware == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课件不存在");
        }
        return courseware;
    }

    /** 课件详情（带 Redis 缓存），用于预览/详情查询。 */
    public Courseware getDetail(Long id) {
        String key = DETAIL_KEY + id;
        Courseware cached = cache.get(key, new TypeReference<Courseware>() {});
        if (cached != null) {
            titleService.enrich(cached);
            return cached;
        }
        Courseware courseware = getRequired(id);
        cache.put(key, courseware, DETAIL_TTL);
        titleService.enrich(courseware);
        return courseware;
    }

    private void evictDetail(Long id) {
        cache.evict(DETAIL_KEY + id);
    }

    /** 重命名课件：扩展名沿用原文件，磁盘文件按 UUID 命名无需改名。 */
    public Courseware rename(Long id, String name) {
        Courseware courseware = getRequired(id);
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "课件名称不能为空");
        }
        String newName = name.trim();
        if (newName.length() > 200) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "课件名称过长");
        }
        String extension = StringUtils.getFilenameExtension(courseware.getFileName());
        courseware.setFileName(extension == null ? newName : newName + "." + extension);
        updateById(courseware);
        titleService.syncDeckTitle(id, newName.replaceFirst("\\.[^.]+$", ""));
        searchService.index(courseware);
        evictDetail(id);
        return courseware;
    }

    /** 删除课件：数据库、搜索索引、原文件与页图目录一并清理。 */
    public void delete(Long id) {
        Courseware courseware = getRequired(id);
        removeById(id);
        searchService.delete(id);
        evictDetail(id);
        storageService.delete(courseware.getFilePath());
        slideRenderService.deleteSlides(id);
    }

    /** 置顶 / 取消置顶课件。 */
    public Courseware pin(Long id, boolean pinned) {
        Courseware courseware = getRequired(id);
        Courseware update = new Courseware();
        update.setId(id);
        update.setPinned(pinned);
        updateById(update);
        courseware.setPinned(pinned);
        searchService.index(courseware);
        evictDetail(id);
        return courseware;
    }

    /** 移动课件到指定文件夹，folderId 为 null 表示根目录。 */
    public Courseware move(Long id, Long folderId) {
        Courseware courseware = getRequired(id);
        if (folderId != null) {
            CoursewareFolder folder = folderService.getById(folderId);
            if (folder == null || !folder.getCourseId().equals(courseware.getCourseId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "目标文件夹不存在");
            }
        }
        // folder_id 可能为 NULL，updateById 会忽略 null 字段，这里用 UpdateWrapper 显式置空
        update(Wrappers.<Courseware>lambdaUpdate()
                .eq(Courseware::getId, id)
                .set(Courseware::getFolderId, folderId));
        courseware.setFolderId(folderId);
        searchService.index(courseware);
        evictDetail(id);
        return courseware;
    }

    /** 记录一次浏览（打开预览弹窗），返回最新浏览次数。 */
    public int recordView(Long id) {
        getRequired(id);
        update(Wrappers.<Courseware>lambdaUpdate()
                .eq(Courseware::getId, id)
                .setSql("view_count = view_count + 1"));
        Courseware updated = getById(id);
        searchService.index(updated);
        evictDetail(id);
        return updated.getViewCount() == null ? 0 : updated.getViewCount();
    }

    public void markStatus(Long id, String status, String errorMsg) {
        Courseware update = new Courseware();
        update.setId(id);
        update.setStatus(status);
        update.setErrorMsg(errorMsg);
        updateById(update);
        searchService.index(getById(id));
        evictDetail(id);
    }

    /** 单页改动后的异步索引重建：只回写切片数，不改状态与页数，避免打断课堂预览。 */
    public void markChunkCount(Long id, int chunkCount) {
        Courseware update = new Courseware();
        update.setId(id);
        update.setChunkCount(chunkCount);
        updateById(update);
        searchService.index(getById(id));
        evictDetail(id);
    }

    public void markReady(Long id, int chunkCount, int slideCount) {
        Courseware update = new Courseware();
        update.setId(id);
        update.setStatus(CoursewareStatus.READY);
        update.setChunkCount(chunkCount);
        update.setSlideCount(slideCount);
        update.setErrorMsg("");
        updateById(update);
        searchService.index(getById(id));
        evictDetail(id);
    }
}
