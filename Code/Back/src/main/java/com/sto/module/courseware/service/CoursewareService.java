package com.sto.module.courseware.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import com.sto.module.courseware.entity.Courseware;
import com.sto.module.courseware.entity.CoursewareStatus;
import com.sto.module.courseware.mapper.CoursewareMapper;
import com.sto.module.courseware.mq.CoursewareParseMessage;
import com.sto.module.courseware.mq.CoursewareParseProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CoursewareService extends ServiceImpl<CoursewareMapper, Courseware> {

    private static final Set<String> SUPPORTED_TYPES = Set.of("pptx", "pdf");
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    private final CourseMapper courseMapper;
    private final FileStorageService storageService;
    private final CoursewareParseProducer producer;

    public Courseware upload(Long courseId, MultipartFile file) {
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
        courseware.setFileName(originalName);
        courseware.setFilePath(relativePath);
        courseware.setFileType(extension);
        courseware.setFileSize(file.getSize());
        courseware.setStatus(CoursewareStatus.PENDING);
        courseware.setChunkCount(0);
        courseware.setSlideCount(0);
        save(courseware);

        producer.send(new CoursewareParseMessage(courseware.getId(), relativePath, extension));
        return courseware;
    }

    public List<Courseware> listByCourse(Long courseId) {
        return list(Wrappers.<Courseware>lambdaQuery()
                .eq(Courseware::getCourseId, courseId)
                .orderByDesc(Courseware::getId));
    }

    public Courseware getRequired(Long id) {
        Courseware courseware = getById(id);
        if (courseware == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课件不存在");
        }
        return courseware;
    }

    public void markStatus(Long id, String status, String errorMsg) {
        Courseware update = new Courseware();
        update.setId(id);
        update.setStatus(status);
        update.setErrorMsg(errorMsg);
        updateById(update);
    }

    public void markReady(Long id, int chunkCount, int slideCount) {
        Courseware update = new Courseware();
        update.setId(id);
        update.setStatus(CoursewareStatus.READY);
        update.setChunkCount(chunkCount);
        update.setSlideCount(slideCount);
        update.setErrorMsg("");
        updateById(update);
    }
}
