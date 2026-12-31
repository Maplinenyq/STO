package com.sto.module.courseware.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 课件搜索索引文档：只存课件元数据，MySQL 仍是唯一事实来源。
 * createdAt 用 ISO 字符串，便于 ES date 解析与前端直接展示。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CoursewareSearchDoc {

    private Long id;

    private String fileName;

    private String fileType;

    private Long courseId;

    private Long folderId;

    private Integer slideCount;

    private Integer viewCount;

    private Integer pinned;

    private String status;

    private String createdAt;

    /** 展示用 AI 标题，不参与检索；查询结果返回前从 deck.json 补齐。 */
    private String aiTitle;

    /** 展示用 AI 副标题，不参与检索。 */
    private String aiSubtitle;
}
