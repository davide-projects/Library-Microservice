package com.apulia.auditservice.repository;

import com.microservice.securityaudit.SecurityAuditEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repository su MongoDB per gli eventi di audit (collection {@code security_events}).
 *
 * <p>Gli eventi sono append-only: {@code security-audit} li inserisce e questo
 * servizio si limita a leggerli per la consultazione.</p>
 */
public interface SecurityAuditEventRepository extends MongoRepository<SecurityAuditEvent, String> {
}
