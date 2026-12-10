package com.sto.module.chat.dto;

import java.util.List;

public record HelpChatResponse(String answer, List<String> actions) {
}
