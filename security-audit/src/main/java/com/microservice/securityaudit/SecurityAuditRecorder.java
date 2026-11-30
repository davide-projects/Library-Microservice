package com.microservice.securityaudit;

public interface SecurityAuditRecorder {

    void recordLoginSucceeded(String username, Integer userId);

    void recordLoginFailed(String username);

    void recordAccessDenied(String username, String requestPath, String httpMethod);
}
