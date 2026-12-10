package com.dio.voicebudget.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String channel;

    @Column(nullable = false, length = 1000)
    private String userCommand;

    @Column(length = 100)
    private String toolName;

    @Column(length = 1000)
    private String toolArguments;

    @Column(length = 2000)
    private String outcome;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected AuditLog() {
    }

    public AuditLog(String channel, String userCommand, String toolName, String toolArguments, String outcome, String status) {
        this.channel = channel;
        this.userCommand = userCommand;
        this.toolName = toolName;
        this.toolArguments = toolArguments;
        this.outcome = outcome;
        this.status = status;
    }

    @PrePersist
    void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getChannel() {
        return channel;
    }

    public String getUserCommand() {
        return userCommand;
    }

    public String getToolName() {
        return toolName;
    }

    public String getToolArguments() {
        return toolArguments;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
