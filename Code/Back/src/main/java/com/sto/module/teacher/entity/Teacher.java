package com.sto.module.teacher.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 数字教师形象：Live2D 模型或静态立绘，供管理员维护、学生选择。
 */
@Data
@TableName("teacher")
public class Teacher {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 任教学科。 */
    private String subject;

    /** 静态形象图片地址，model_type=image 时展示。 */
    private String avatarUrl;

    /** live2d：使用 Live2D 模型；image：使用静态立绘。 */
    private String modelType;

    /** Live2D 模型配置路径，model_type=live2d 时使用。 */
    private String live2dModel;

    /** 课堂开场白。 */
    private String greeting;

    /** 标签，逗号分隔。 */
    private String tags;

    private Integer sortOrder;

    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
