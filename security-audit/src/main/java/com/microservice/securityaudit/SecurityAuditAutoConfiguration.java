package com.microservice.securityaudit;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.core.MongoOperations;

@AutoConfiguration
public class SecurityAuditAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SecurityAuditRecorder securityAuditRecorder(MongoOperations mongoOperations) {
        return new MongoSecurityAuditRecorder(mongoOperations);
    }
}
