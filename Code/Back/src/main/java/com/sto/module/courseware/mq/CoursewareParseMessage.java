package com.sto.module.courseware.mq;

import java.io.Serializable;

/**
 * @param reindexOnly true 表示「单页改动后的索引重建」：只重新解析、分块、向量化并刷新索引，
 *                    不改动课件状态、不重新渲染页图（页图已由增量渲染完成）
 */
public record CoursewareParseMessage(Long coursewareId, String relativePath, String fileType,
                                     boolean reindexOnly) implements Serializable {

    /** 上传 / 导入 / 生成的完整解析：保持三参调用点不变。 */
    public CoursewareParseMessage(Long coursewareId, String relativePath, String fileType) {
        this(coursewareId, relativePath, fileType, false);
    }
}
