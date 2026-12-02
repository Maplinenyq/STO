package com.sto.module.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sto.module.course.dto.CourseCreateRequest;
import com.sto.module.course.entity.Course;

import java.util.List;

public interface CourseService extends IService<Course> {

    List<Course> listAll();

    Page<Course> pageOf(long current, long size);

    Course getRequired(Long id);

    Course create(CourseCreateRequest request, Long teacherId);
}
