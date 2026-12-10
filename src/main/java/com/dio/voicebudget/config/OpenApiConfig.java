package com.dio.voicebudget.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI voiceBudgetOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("DIO Spring AI Voice Budget API")
                        .version("1.0.0")
                        .description("API Inteligente de Orçamento por Voz com Spring Boot 3, Spring AI (Whisper Transcription, GPT Tool Calling, TTS Speech), Auditoria e Analytics.")
                        .contact(new Contact()
                                .name("Lucas Rocha")
                                .url("https://github.com/lcszero44-cell"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")));
    }
}
