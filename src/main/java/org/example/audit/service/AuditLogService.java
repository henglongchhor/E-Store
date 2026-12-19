package org.example.audit.service;

import org.example.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {
    void record(String actorEmail, String action, String entityType, Object entityId, String details);
    Page<AuditLog> getAll(Pageable pageable);
}
