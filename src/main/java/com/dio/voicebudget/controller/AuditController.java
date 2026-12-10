package com.dio.voicebudget.controller;

import com.dio.voicebudget.dto.AuditLogResponse;
import com.dio.voicebudget.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@Tag(name = "Auditoria de IA", description = "Histórico de comandos interpretados pela IA e ferramentas (Tools) executadas")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @Operation(summary = "Listar os últimos 50 registros de auditoria de comandos e Tool Calling")
    public ResponseEntity<List<AuditLogResponse>> listRecent() {
        return ResponseEntity.ok(auditService.findRecent());
    }
}
