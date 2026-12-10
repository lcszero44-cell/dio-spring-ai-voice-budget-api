package com.dio.voicebudget.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatAssistantRequest(
        @NotBlank(message = "A mensagem do comando não pode estar vazia.")
        String message
) {
}
