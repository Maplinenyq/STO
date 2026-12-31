package com.sto.module.courseware.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("courseware")
public class Courseware {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    /** 所属文件夹，NULL 表示根目录。 */
    private Long folderId;

    private String fileName;

    private String filePath;

    private String fileType;

    private Long fileSize;

    private String status;

    private Integer chunkCount;

    private Integer slideCount;

    /** 浏览次数：每次打开课件预览弹窗 +1。 */
    private Integer viewCount;

    /** 是否置顶，置顶课件排在文件列表前面。 */
    private Boolean pinned;

    private String errorMsg;

    /** AI 生成的展示标题（来自 deck.json，不落库，列表/详情返回前由后端补齐）。 */
    @TableField(exist = false)
    private String aiTitle;

    /** AI 生成的展示副标题（deck.json 的 subtitle，不落库）。 */
    @TableField(exist = false)
    private String aiSubtitle;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
