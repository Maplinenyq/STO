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
 * 课件切片：正文 + 向量都放在 MongoDB，向量召回在应用层做余弦计算。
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
