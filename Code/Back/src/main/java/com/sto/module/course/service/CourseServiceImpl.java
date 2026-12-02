package com.sto.module.course.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.course.dto.CourseCreateRequest;
import com.sto.module.course.entity.Course;
import com.sto.module.course.mapper.CourseMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseServiceImpl extends ServiceImpl<CourseMapper, Course> implements CourseService {

    @Override
    public List<Course> listAll() {
        return list(Wrappers.<Course>lambdaQuery().orderByDesc(Course::getId));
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
        return course;
    }
}
