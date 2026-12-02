package com.sto.module.chat.service;

import com.sto.module.chat.document.ChatMessageDoc;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    private final MongoTemplate mongoTemplate;

    public void save(String conversationId, Long courseId, Long userId, String role, String content) {
        ChatMessageDoc document = new ChatMessageDoc(
                null, conversationId, courseId, userId, role, content, Instant.now());
        mongoTemplate.save(document);
    }

    /**
     * 取最近 N 条对话，返回时恢复为时间正序，直接用于提示词。
     */
    public List<Message> recent(String conversationId, int limit) {
        Query query = Query.query(Criteria.where("conversationId").is(conversationId))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(limit);
        List<ChatMessageDoc> documents = mongoTemplate.find(query, ChatMessageDoc.class);
        Collections.reverse(documents);

        List<Message> messages = new ArrayList<>(documents.size());
        for (ChatMessageDoc document : documents) {
            if ("user".equals(document.getRole())) {
                messages.add(new UserMessage(document.getContent()));
            } else if ("assistant".equals(document.getRole())) {
                messages.add(new AssistantMessage(document.getContent()));
            }
        }
        return messages;
    }
}
