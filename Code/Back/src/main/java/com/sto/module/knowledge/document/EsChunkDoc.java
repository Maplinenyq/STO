package com.sto.module.knowledge.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Elasticsearch 中的切片文档：正文 + 元数据 + 向量。
 * 关键词（BM25）与向量（HNSW knn）召回都在同一个索引内完成。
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

    /** 与 sto.vector.embedding-dims 一致，对应 mapping 中的 dense_vector 字段。 */
    private List<Float> embedding;
}
