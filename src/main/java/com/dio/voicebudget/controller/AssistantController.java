package com.dio.voicebudget.controller;

import com.dio.voicebudget.dto.ChatAssistantRequest;
import com.dio.voicebudget.dto.ChatAssistantResponse;
import com.dio.voicebudget.dto.VoiceAssistantResponse;
import com.dio.voicebudget.service.VoiceAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/assistant")
@Tag(name = "Assistente Inteligente (Voz & Chat)", description = "Endpoints multimodais com Spring AI: Transcrição (Whisper), Tool Calling (GPT) e Síntese de Voz (TTS)")
public class AssistantController {

    private final VoiceAssistantService voiceAssistantService;

    public AssistantController(VoiceAssistantService voiceAssistantService) {
        this.voiceAssistantService = voiceAssistantService;
    }

    @PostMapping(value = "/voice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Processar comando de voz completo (Áudio -> Texto -> Tool Calling -> Áudio MP3 + JSON)",
            description = "Recebe um arquivo de áudio, transcreve via TranscriptionModel, executa ferramentas financeiras via ChatClient e devolve texto transcrito, resposta textual e áudio MP3 em Base64."
    )
    public ResponseEntity<VoiceAssistantResponse> processVoice(@RequestParam("audio") MultipartFile audio) {
        return ResponseEntity.ok(voiceAssistantService.processVoiceCommand(audio));
    }

    @PostMapping(value = "/voice/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/mpeg")
    @Operation(
            summary = "Processar comando de voz retornando diretamente o arquivo MP3",
            description = "Fluxo compatível com download/reprodução direta do áudio MP3 sintetizado pela Speech API."
    )
    public ResponseEntity<Resource> processVoiceAsAudio(@RequestParam("audio") MultipartFile audio) {
        byte[] mp3 = voiceAssistantService.processVoiceCommandAsRawAudio(audio);
        ByteArrayResource resource = new ByteArrayResource(mp3);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("assistant-response.mp3").build().toString())
                .body(resource);
    }

    @PostMapping("/chat")
    @Operation(
            summary = "Processar comando financeiro em texto via IA + Tool Calling",
            description = "Permite testar comandos naturais diretamente em JSON (ex: 'Gastei 85 reais no mercado' ou 'Quanto gastei com alimentação?') sem enviar arquivo de áudio."
    )
    public ResponseEntity<ChatAssistantResponse> processChat(@Valid @RequestBody ChatAssistantRequest request) {
        return ResponseEntity.ok(voiceAssistantService.processTextCommand(request.message()));
    }
}
