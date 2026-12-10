package com.dio.voicebudget.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class AiConfig {

    @Bean
    public ChatClient financialChatClient(
            ChatClient.Builder chatClientBuilder,
            FinancialTools financialTools,
            @Value("classpath:prompts/system-message.st") Resource systemPromptResource
    ) throws IOException {
        String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8);
        return chatClientBuilder
                .defaultSystem(systemPrompt)
                .defaultTools(financialTools)
                .build();
    }
}
