package com.dio.voicebudget.dto;

import com.dio.voicebudget.domain.AuditLog;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String channel,
        String userCommand,
        String toolName,
        String toolArguments,
        String outcome,
        String status,
        LocalDateTime createdAt
) {
    public static AuditLogResponse from(AuditLog auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getChannel(),
                auditLog.getUserCommand(),
                auditLog.getToolName(),
                auditLog.getToolArguments(),
                auditLog.getOutcome(),
                auditLog.getStatus(),
                auditLog.getCreatedAt()
        );
    }
}
