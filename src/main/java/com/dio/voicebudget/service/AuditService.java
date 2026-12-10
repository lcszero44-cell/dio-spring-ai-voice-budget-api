package com.dio.voicebudget.service;

import com.dio.voicebudget.domain.AuditLog;
import com.dio.voicebudget.dto.AuditLogResponse;
import com.dio.voicebudget.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public AuditLog record(String channel, String userCommand, String toolName, String toolArguments, String outcome, String status) {
        AuditLog entry = new AuditLog(
                truncate(channel, 30),
                truncate(userCommand, 1000),
                truncate(toolName, 100),
                truncate(toolArguments, 1000),
                truncate(outcome, 2000),
                truncate(status, 30)
        );
        AuditLog saved = auditLogRepository.save(entry);
        log.info("AUDIT [channel={}, tool={}, status={}] cmd='{}'", channel, toolName, status, truncate(userCommand, 120));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> findRecent() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc()
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 3) + "...";
    }
}
