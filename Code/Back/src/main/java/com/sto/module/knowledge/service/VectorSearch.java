package com.sto.module.knowledge.service;

import com.sto.module.knowledge.dto.RetrievedChunk;

import java.util.List;

/**
 * 向量召回入口。默认走 ES 的 dense_vector knn；把 sto.vector.engine 设为 mongo
 * 可一键退回旧的应用层余弦扫描实现，便于改造期间对照与回滚。
 */
public interface VectorSearch {

    List<RetrievedChunk> search(Long courseId, String question);

    /** 索引/数据变更后通知实现清理缓存；ES 实现无缓存，默认空操作。 */
    default void invalidate(Long courseId) {
    }
}
