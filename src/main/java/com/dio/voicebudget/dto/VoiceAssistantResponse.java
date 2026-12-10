package com.dio.voicebudget.dto;

import java.time.LocalDateTime;

public record VoiceAssistantResponse(
        String transcribedText,
        String assistantReply,
        String audioBase64,
        String audioContentType,
        int audioSizeBytes,
        LocalDateTime timestamp
) {
}
