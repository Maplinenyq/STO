package com.sto.module.knowledge.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

/**
 * 课件切片归档：正文 + 向量都放在 MongoDB，作为 ES 索引回填的 source of truth；
 * 仅在 sto.vector.engine=mongo 的旧版引擎下用于应用层余弦召回。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "courseware_chunk")
@CompoundIndex(name = "idx_course", def = "{'courseId': 1}")
public class ChunkDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private String chunkId;

    private Long courseId;

    private Long coursewareId;

    private Integer pageNo;

    private String chapter;

    private String content;

    private List<Float> embedding;

    private Instant createdAt;
}
