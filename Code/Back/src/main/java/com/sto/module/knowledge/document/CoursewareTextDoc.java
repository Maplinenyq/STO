package com.sto.module.knowledge.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "courseware_text")
public class CoursewareTextDoc {

    @Id
    private String id;

    @Indexed
    private Long coursewareId;

    private Long courseId;

    private String content;

    private Instant createdAt;
}
