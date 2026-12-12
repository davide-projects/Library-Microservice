package com.apulia.auditservice.web.dto;

import java.time.Instant;

/**
 * Rappresentazione pubblica di un evento di audit restituita dall'endpoint di
 * ricerca. Non espone mai credenziali o token.
 */
public record AuditEventResponse(
        String id,
        String eventType,
        Instant occurredAt,
        String username,
        Integer userId,
        String requestPath,
        String httpMethod) {
}
