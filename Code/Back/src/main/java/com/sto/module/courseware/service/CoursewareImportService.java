package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.courseware.dto.CoursewareImportResult;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareStatus;
import com.sto.module.courseware.mq.CoursewareParseMessage;
import com.sto.module.courseware.mq.CoursewareParseProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * 从本地目录（默认工作区下 Class 文件夹）扫描 PPT/PDF 并导入为课件。
 * 文件会被复制一份到 data/uploads 统一管理，MySQL 只存相对路径，再发 MQ 触发解析。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoursewareImportService {

    private static final Set<String> SUPPORTED_EXT = Set.of("pptx", "pdf");
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    private final CourseMapper courseMapper;
    private final CoursewareService coursewareService;
    private final FileStorageService storageService;
    private final CoursewareParseProducer producer;
    private final CoursewareSearchService searchService;
    private final RedissonClient redissonClient;

    private static final String IMPORT_LOCK_KEY = "sto:courseware:import:lock";

    @Value("${sto.courseware.import-dir:./Class}")
    private String importDir;

    @Value("${sto.courseware.default-import-course-id:1}")
    private Long defaultCourseId;

    /** 解析并创建导入目录，返回其绝对路径。 */
    public Path importDirectory() {
        Path dir = Paths.get(importDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            log.warn("无法创建课件导入目录 {}: {}", dir, e.getMessage());
        }
        return dir;
    }

    /**
     * 扫描导入目录，将新的 pptx/pdf 导入到指定课程（不传则用默认课程）。
     * 幂等：同课程下「文件名 + 文件大小」相同则跳过。
     */
    public CoursewareImportResult importFromDirectory(Long courseId, Long folderId) {
        // 分布式锁：避免启动自动导入与手动导入、或多次点击并发重复导入同一批文件
        RLock lock = redissonClient.getLock(IMPORT_LOCK_KEY);
        boolean locked = false;
        try {
            locked = lock.tryLock(0, 120, TimeUnit.SECONDS);
            if (!locked) {
                return new CoursewareImportResult(0, 0, List.of("已有导入任务正在进行，请稍后再试"));
            }
            return doImportFromDirectory(courseId, folderId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new CoursewareImportResult(0, 0, List.of("导入被中断，请重试"));
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private CoursewareImportResult doImportFromDirectory(Long courseId, Long folderId) {
        Long targetCourseId = courseId != null ? courseId : defaultCourseId;
        Course course = courseMapper.selectById(targetCourseId);
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在，无法导入");
        }
        Path dir = importDirectory();
        List<String> messages = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            messages.add("导入目录不存在：" + dir);
            return new CoursewareImportResult(0, 0, messages);
        }
        int imported = 0;
        int skipped = 0;
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> list = files.filter(Files::isRegularFile).toList();
            for (Path file : list) {
                String name = file.getFileName().toString();
                String ext = StringUtils.getFilenameExtension(name);
                ext = ext == null ? "" : ext.toLowerCase();
                if (!SUPPORTED_EXT.contains(ext)) {
                    continue;
                }
                long size;
                try {
                    size = Files.size(file);
                } catch (IOException e) {
                    messages.add("跳过（无法读取大小）：" + name);
                    skipped++;
                    continue;
                }
                if (size > MAX_FILE_SIZE) {
                    messages.add("跳过（超过 50MB）：" + name);
                    skipped++;
                    continue;
                }
                Long exists = coursewareService.count(Wrappers.<Courseware>lambdaQuery()
                        .eq(Courseware::getCourseId, targetCourseId)
                        .eq(Courseware::getFileName, name)
                        .eq(Courseware::getFileSize, size));
                if (exists != null && exists > 0) {
                    messages.add("跳过（已存在）：" + name);
                    skipped++;
                    continue;
                }
                try {
                    String relativePath = storageService.saveFile(targetCourseId, file);
                    Courseware cw = new Courseware();
                    cw.setCourseId(targetCourseId);
                    cw.setFolderId(folderId);
                    cw.setFileName(name);
                    cw.setFilePath(relativePath);
                    cw.setFileType(ext);
                    cw.setFileSize(size);
                    cw.setStatus(CoursewareStatus.PENDING);
                    cw.setChunkCount(0);
                    cw.setSlideCount(0);
                    coursewareService.save(cw);
                    searchService.index(cw);
                    producer.send(new CoursewareParseMessage(cw.getId(), relativePath, ext));
                    imported++;
                    messages.add("已导入：" + name);
                } catch (Exception e) {
                    log.warn("导入课件失败 {}: {}", name, e.getMessage());
                    messages.add("导入失败（" + name + "）：" + e.getMessage());
                    skipped++;
                }
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "扫描导入目录失败", e);
        }
        log.info("课件导入完成：目录 {}，导入 {}，跳过 {}", dir, imported, skipped);
        return new CoursewareImportResult(imported, skipped, messages);
    }
}
