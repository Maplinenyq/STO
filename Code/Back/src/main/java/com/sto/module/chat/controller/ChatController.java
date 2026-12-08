package com.sto.module.chat.controller;

import com.sto.common.api.Result;
import com.sto.module.chat.dto.ChatRequest;
import com.sto.module.chat.dto.PrepChatRequest;
import com.sto.module.chat.dto.PrepChatResponse;
import com.sto.module.chat.dto.PrepTitleRequest;
import com.sto.module.chat.service.ChatService;
import com.sto.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest request,
                             @AuthenticationPrincipal LoginUser loginUser) {
        SseEmitter emitter = new SseEmitter(300_000L);
        chatService.stream(request, loginUser.getUserId(), emitter);
        return emitter;
    }

    @PostMapping("/prep")
    public Result<PrepChatResponse> prep(@Valid @RequestBody PrepChatRequest request,
                                         @AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(chatService.prepReply(request, loginUser.getUserId()));
    }

    @PostMapping(value = "/prep/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter prepStream(@Valid @RequestBody PrepChatRequest request,
                                 @AuthenticationPrincipal LoginUser loginUser) {
        SseEmitter emitter = new SseEmitter(300_000L);
        chatService.prepStream(request, loginUser.getUserId(), emitter);
        return emitter;
    }

    @PostMapping("/prep/title")
    public Result<Map<String, String>> prepTitle(@Valid @RequestBody PrepTitleRequest request) {
        return Result.ok(Map.of("title", chatService.summarizeTopic(request.topic())));
    }
}
