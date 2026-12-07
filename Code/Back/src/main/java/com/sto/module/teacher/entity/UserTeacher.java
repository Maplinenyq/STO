package com.sto.module.teacher.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户选择的教师，每个用户最多保留一条记录。
 */
@Data
@TableName("user_teacher")
public class UserTeacher {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long teacherId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
