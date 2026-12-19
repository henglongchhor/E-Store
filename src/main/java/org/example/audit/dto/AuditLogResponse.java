package org.example.audit.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.audit.entity.AuditLog;

import java.time.LocalDateTime;

@Getter @Builder
public class AuditLogResponse {
    private Long id;
    private String actorEmail;
    private String action;
    private String entityType;
    private String entityId;
    private String details;
    private LocalDateTime createdAt;

    public static AuditLogResponse from(AuditLog log) {
        return AuditLogResponse.builder().id(log.getId()).actorEmail(log.getActorEmail())
                .action(log.getAction()).entityType(log.getEntityType()).entityId(log.getEntityId())
                .details(log.getDetails()).createdAt(log.getCreatedAt()).build();
    }
}
