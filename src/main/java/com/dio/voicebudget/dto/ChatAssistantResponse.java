package com.dio.voicebudget.dto;

import java.time.LocalDateTime;

public record ChatAssistantResponse(
        String userMessage,
        String assistantReply,
        LocalDateTime timestamp
) {
}
