package com.sto.module.chat.controller;

import com.sto.common.api.Result;
import com.sto.module.chat.dto.ChatRequest;
import com.sto.module.chat.dto.HelpChatRequest;
import com.sto.module.chat.dto.HelpChatResponse;
import com.sto.module.chat.dto.PrepChatRequest;
import com.sto.module.chat.dto.PrepChatResponse;
import com.sto.module.chat.dto.PrepContextRequest;
import com.sto.module.chat.dto.PrepConversationDetail;
import com.sto.module.chat.dto.PrepConversationDto;
import com.sto.module.chat.dto.PrepRenameRequest;
import com.sto.module.chat.dto.PrepRollbackRequest;
import com.sto.module.chat.dto.PrepTitleRequest;
import com.sto.module.chat.service.ChatService;
import com.sto.module.chat.service.PrepConversationService;
import com.sto.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final PrepConversationService prepConversationService;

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

    /**
     * 阿优悬浮助手：平台使用答疑，返回回答与可点击入口。
     */
    @PostMapping("/help")
    public Result<HelpChatResponse> help(@Valid @RequestBody HelpChatRequest request) {
        return Result.ok(chatService.helpReply(request.question()));
    }

    /**
     * 首页「历史对话」：当前用户的备课会话，按更新时间倒序。
     */
    @GetMapping("/prep/conversations")
    public Result<List<PrepConversationDto>> conversations(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(prepConversationService.list(loginUser.getUserId()));
    }

    @GetMapping("/prep/conversations/{id}")
    public Result<PrepConversationDetail> conversation(@PathVariable String id,
                                                       @AuthenticationPrincipal LoginUser loginUser) {
        PrepConversationDetail detail = prepConversationService.detail(id, loginUser.getUserId());
        if (detail == null) {
            return Result.fail(404, "会话不存在或已过期");
        }
        return Result.ok(detail);
    }

    @PutMapping("/prep/conversations/{id}/title")
    public Result<Void> renameConversation(@PathVariable String id,
                                           @Valid @RequestBody PrepRenameRequest request,
                                           @AuthenticationPrincipal LoginUser loginUser) {
        if (!prepConversationService.rename(id, loginUser.getUserId(), request.title())) {
            return Result.fail(404, "会话不存在或已过期");
        }
        return Result.ok();
    }

    /**
     * 把课件 / 场景绑定到会话：搜索场景选中课件、课件备课进入时都会调用。
     */
    @PostMapping("/prep/conversations/{id}/context")
    public Result<Void> bindContext(@PathVariable String id,
                                    @RequestBody(required = false) PrepContextRequest request,
                                    @AuthenticationPrincipal LoginUser loginUser) {
        if (request != null) {
            prepConversationService.bindContext(id, loginUser.getUserId(), request.coursewareId(),
                    request.teacherId(), request.scene(), request.title(), request.topic());
        }
        return Result.ok();
    }

    @DeleteMapping("/prep/conversations/{id}")
    public Result<Void> deleteConversation(@PathVariable String id,
                                           @AuthenticationPrincipal LoginUser loginUser) {
        if (!prepConversationService.delete(id, loginUser.getUserId())) {
            return Result.fail(404, "会话不存在或已过期");
        }
        return Result.ok();
    }

    /**
     * 生成课件完成后补记这一轮的工具调用次数与耗时，供历史对话回放显示。
     */
    @PostMapping("/prep/conversations/{id}/stats")
    public Result<Void> appendConversationStats(@PathVariable String id,
                                                @RequestBody(required = false) java.util.Map<String, Object> body,
                                                @AuthenticationPrincipal LoginUser loginUser) {
        int skills = body == null ? 0 : toInt(body.get("skills"));
        int seconds = body == null ? 0 : toInt(body.get("seconds"));
        prepConversationService.addStats(id, loginUser.getUserId(), skills, seconds);
        return Result.ok();
    }

    private int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    /**
     * 撤回最近一轮对话，前端「撤回」按钮使用。
     */
    @PostMapping("/prep/conversations/{id}/rollback")
    public Result<Void> rollbackConversation(@PathVariable String id,
                                             @RequestBody(required = false) PrepRollbackRequest request,
                                             @AuthenticationPrincipal LoginUser loginUser) {
        PrepRollbackRequest safe = request == null ? new PrepRollbackRequest(2) : request;
        prepConversationService.rollback(id, loginUser.getUserId(), safe.safeCount());
        return Result.ok();
    }
}
