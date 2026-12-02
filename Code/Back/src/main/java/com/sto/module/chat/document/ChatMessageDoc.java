package com.sto.module.chat.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "chat_message")
@CompoundIndex(name = "idx_conversation_time", def = "{'conversationId': 1, 'createdAt': 1}")
public class ChatMessageDoc {

    @Id
    private String id;

    @Indexed
    private String conversationId;

    private Long courseId;

    private Long userId;

    /**
     * user / assistant
     */
    private String role;

    private String content;

    private Instant createdAt;
}
