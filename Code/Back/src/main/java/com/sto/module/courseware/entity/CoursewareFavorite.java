package com.sto.module.courseware.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户课件收藏：学生「我的课程」只展示自己收藏的课件。
 */
@Data
@TableName("courseware_favorite")
public class CoursewareFavorite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long coursewareId;

    /** 学生个人文件夹 ID，NULL 表示未分类（根目录）。 */
    private Long folderId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
