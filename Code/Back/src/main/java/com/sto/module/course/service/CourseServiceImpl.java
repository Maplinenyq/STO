package com.sto.module.course.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.sto.common.api.ErrorCode;
import com.sto.common.cache.RedisCacheService;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.dto.CourseCreateRequest;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    /** 课程列表变更很少，缓存 10 分钟，创建课程时主动失效。 */
    private static final String COURSE_LIST_KEY = "sto:course:list";
    private static final Duration COURSE_LIST_TTL = Duration.ofMinutes(10);

    private final RedisCacheService cache;

    @Override
    public List<Course> listAll() {
        List<Course> cached = cache.get(COURSE_LIST_KEY, new TypeReference<List<Course>>() {});
        if (cached != null) {
            return cached;
        }
        List<Course> list = list(Wrappers.<Course>lambdaQuery().orderByDesc(Course::getId));
        cache.put(COURSE_LIST_KEY, list, COURSE_LIST_TTL);
        return list;
    }

    @Override
    public Page<Course> pageOf(long current, long size) {
        return page(new Page<>(current, size),
                Wrappers.<Course>lambdaQuery().orderByDesc(Course::getId));
    }

    @Override
    public Course getRequired(Long id) {
        Course course = getById(id);
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        return course;
    }

    @Override
    public Course create(CourseCreateRequest request, Long teacherId) {
        Course course = new Course();
        course.setName(request.name());
        course.setCode(request.code());
        course.setDescription(request.description());
        course.setTeacherId(teacherId);
        course.setStatus("ACTIVE");
        save(course);
        cache.evict(COURSE_LIST_KEY);
        return course;
    }
}
