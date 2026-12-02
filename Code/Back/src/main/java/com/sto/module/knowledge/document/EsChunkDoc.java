package com.sto.module.knowledge.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Elasticsearch 中的切片文档：只保留正文与元数据，向量在 MongoDB。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EsChunkDoc {

    private String chunkId;

    private Long courseId;

    private Long coursewareId;

    private Integer pageNo;

    private String chapter;

    private String content;
}
