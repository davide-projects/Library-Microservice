package com.microservice.audit;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Base class for persisted entities that must record who created and updated them, and when.
 *
 * <p>The four fields are managed by Spring Data JPA auditing through
 * {@link AuditingEntityListener} and have no setters, so business code cannot forge the audit
 * trail. The author comes from {@link SecurityAuditorAware}, which resolves the current request
 * identity.</p>
 *
 * <p>The fields are internal bookkeeping, not part of the REST contract: they are ignored by
 * Jackson and exposed only by the dedicated audit endpoints.</p>
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Audited
public abstract class AuditableEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false, length = 50)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 50)
    private String updatedBy;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected AuditableEntity() {
        // Required by JPA
    }

    @JsonIgnore
    public Instant getCreatedAt() {
        return createdAt;
    }

    @JsonIgnore
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    @JsonIgnore
    public String getCreatedBy() {
        return createdBy;
    }

    @JsonIgnore
    public String getUpdatedBy() {
        return updatedBy;
    }

    @JsonIgnore
    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void markDeleted() {
        if (deletedAt == null) {
            deletedAt = Instant.now();
        }
    }
}
