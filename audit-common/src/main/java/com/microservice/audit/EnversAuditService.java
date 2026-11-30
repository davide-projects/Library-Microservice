package com.microservice.audit;

import jakarta.persistence.EntityManager;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.DefaultRevisionEntity;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;

import java.time.Instant;
import java.util.List;
import java.util.function.BiFunction;

public class EnversAuditService {

    private final BiFunction<Class<?>, Object, List<?>> revisionQuery;

    public EnversAuditService(EntityManager entityManager) {
        this((entityType, entityId) -> {
            AuditReader auditReader = AuditReaderFactory.get(entityManager);
            return auditReader.createQuery()
                    .forRevisionsOfEntity(entityType, false, true)
                    .add(AuditEntity.id().eq(entityId))
                    .addOrder(AuditEntity.revisionNumber().asc())
                    .getResultList();
        });
    }

    EnversAuditService(BiFunction<Class<?>, Object, List<?>> revisionQuery) {
        this.revisionQuery = revisionQuery;
    }

    public <T> List<AuditRevision<T>> getRevisions(Class<T> entityType, Object entityId) {
        return revisionQuery.apply(entityType, entityId).stream()
                .map(result -> toRevision(entityType, result))
                .toList();
    }

    private <T> AuditRevision<T> toRevision(Class<T> entityType, Object result) {
        Object[] revisionData = (Object[]) result;
        T entity = entityType.cast(revisionData[0]);
        DefaultRevisionEntity revision = (DefaultRevisionEntity) revisionData[1];
        RevisionType revisionType = (RevisionType) revisionData[2];
        return new AuditRevision<>(
                revision.getId(),
                Instant.ofEpochMilli(revision.getTimestamp()),
                revisionType,
                entity);
    }
}
