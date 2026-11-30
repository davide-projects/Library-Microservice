package com.microservice.securityaudit;

import org.springframework.data.mongodb.core.MongoOperations;

import java.util.Objects;

public final class MongoSecurityAuditRecorder implements SecurityAuditRecorder {

    private final MongoOperations mongoOperations;

    public MongoSecurityAuditRecorder(MongoOperations mongoOperations) {
        this.mongoOperations = Objects.requireNonNull(mongoOperations, "mongoOperations must not be null");
    }

    @Override
    public void recordLoginSucceeded(String username, Integer userId) {
        mongoOperations.insert(SecurityAuditEvent.loginSucceeded(username, userId));
    }

    @Override
    public void recordLoginFailed(String username) {
        mongoOperations.insert(SecurityAuditEvent.loginFailed(username));
    }

    @Override
    public void recordAccessDenied(String username, String requestPath, String httpMethod) {
        mongoOperations.insert(SecurityAuditEvent.accessDenied(username, requestPath, httpMethod));
    }
}
