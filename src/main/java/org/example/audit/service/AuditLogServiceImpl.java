package org.example.audit.service;

import lombok.RequiredArgsConstructor;
import org.example.audit.entity.AuditLog;
import org.example.audit.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogServiceImpl implements AuditLogService {
    private final AuditLogRepository repository;

    @Override @Transactional
    public void record(String actorEmail, String action, String entityType, Object entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActorEmail(actorEmail == null ? "SYSTEM" : actorEmail);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId == null ? null : entityId.toString());
        log.setDetails(details);
        repository.save(log);
    }

    @Override public Page<AuditLog> getAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
}
