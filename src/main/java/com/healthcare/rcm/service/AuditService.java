package com.healthcare.rcm.service;

import com.healthcare.rcm.entity.AuditLog;
import com.healthcare.rcm.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public void record(String actorUsername, String action, String entityType, String entityId, String details) {
        AuditLog logEntry = AuditLog.builder()
                .actorUsername(actorUsername)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .details(details)
                .build();
        auditLogRepository.save(logEntry);
    }
}
