package com.sto.module.courseware.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课件文件夹，支持多级嵌套（parentId 为 NULL 表示根目录）。
 */
@Data
@TableName("courseware_folder")
public class CoursewareFolder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    private Long parentId;

    /** 所有者：NULL 表示教师/管理员共享文件夹，否则为学生个人文件夹。 */
    private Long userId;

    private String name;

    /** 是否置顶，置顶文件夹排在列表前面。 */
    private Boolean pinned;

    /** 该文件夹下的课件数量，非数据库字段，用于列表展示。 */
    @TableField(exist = false)
    private Long itemCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
