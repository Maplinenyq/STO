package com.sto.module.chat.dto;

import java.util.List;

public record PrepChatResponse(String answer, List<String> suggestions) {
}
