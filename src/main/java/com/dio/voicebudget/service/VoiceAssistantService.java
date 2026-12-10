package com.dio.voicebudget.service;

import com.dio.voicebudget.dto.ChatAssistantResponse;
import com.dio.voicebudget.dto.VoiceAssistantResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiAudioTranscriptionModel;
import org.springframework.ai.openai.audio.speech.SpeechModel;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class VoiceAssistantService {

    private final OpenAiAudioTranscriptionModel transcriptionModel;
    private final ChatClient financialChatClient;
    private final SpeechModel speechModel;
    private final AuditService auditService;

    public VoiceAssistantService(
            OpenAiAudioTranscriptionModel transcriptionModel,
            ChatClient financialChatClient,
            SpeechModel speechModel,
            AuditService auditService
    ) {
        this.transcriptionModel = transcriptionModel;
        this.financialChatClient = financialChatClient;
        this.speechModel = speechModel;
        this.auditService = auditService;
    }

    public ChatAssistantResponse processTextCommand(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("A mensagem do comando não pode estar vazia.");
        }

        String assistantReply = financialChatClient
                .prompt()
                .user(userMessage.trim())
                .call()
                .content();

        String safeReply = assistantReply != null ? assistantReply : "Comando processado com sucesso.";
        auditService.record("CHAT", userMessage.trim(), "ChatClient", null, safeReply, "SUCCESS");

        return new ChatAssistantResponse(userMessage.trim(), safeReply, LocalDateTime.now());
    }

    public VoiceAssistantResponse processVoiceCommand(MultipartFile audioFile) {
        if (audioFile == null || audioFile.isEmpty()) {
            throw new IllegalArgumentException("O arquivo de áudio é obrigatório e não pode estar vazio.");
        }

        String transcribedText = transcriptionModel.call(audioFile.getResource());
        if (transcribedText == null || transcribedText.isBlank()) {
            throw new IllegalArgumentException("Não foi possível transcrever fala compreensível no áudio enviado.");
        }

        String assistantReply = financialChatClient
                .prompt()
                .user(transcribedText.trim())
                .call()
                .content();

        String safeReply = assistantReply != null ? assistantReply : "Comando de voz processado com sucesso.";
        byte[] audioBytes = speechModel.call(safeReply);
        String audioBase64 = Base64.getEncoder().encodeToString(audioBytes);

        auditService.record("VOICE", transcribedText.trim(), "Transcription+Chat+Speech", audioFile.getOriginalFilename(), safeReply, "SUCCESS");

        return new VoiceAssistantResponse(
                transcribedText.trim(),
                safeReply,
                audioBase64,
                "audio/mpeg",
                audioBytes.length,
                LocalDateTime.now()
        );
    }

    public byte[] processVoiceCommandAsRawAudio(MultipartFile audioFile) {
        VoiceAssistantResponse response = processVoiceCommand(audioFile);
        return Base64.getDecoder().decode(response.audioBase64());
    }
}
