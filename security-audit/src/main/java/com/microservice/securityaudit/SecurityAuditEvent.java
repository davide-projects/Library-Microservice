package com.microservice.securityaudit;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "security_events")
public record SecurityAuditEvent(
        @Id String id,
        String eventType,
        Instant occurredAt,
        String username,
        Integer userId,
        String requestPath,
        String httpMethod) {

    public static SecurityAuditEvent loginSucceeded(String username, Integer userId) {
        return new SecurityAuditEvent(null, "LOGIN_SUCCESS", Instant.now(),
                username, userId, "/auth/login", "POST");
    }

    public static SecurityAuditEvent loginFailed(String username) {
        return new SecurityAuditEvent(null, "LOGIN_FAILURE", Instant.now(),
                username, null, "/auth/login", "POST");
    }

    public static SecurityAuditEvent accessDenied(
            String username, String requestPath, String httpMethod) {
        return new SecurityAuditEvent(null, "ACCESS_DENIED", Instant.now(),
                username, null, requestPath, httpMethod);
    }
}
