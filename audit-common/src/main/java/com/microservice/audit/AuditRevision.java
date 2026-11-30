package com.microservice.audit;

import org.hibernate.envers.RevisionType;

import java.time.Instant;

public record AuditRevision<T>(
        Integer revisionNumber,
        Instant revisionDate,
        RevisionType revisionType,
        T entity) {
}
