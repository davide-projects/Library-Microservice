package com.microservice.audit;

import org.hibernate.envers.DefaultRevisionEntity;
import org.hibernate.envers.RevisionType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnversAuditServiceTest {

    @Test
    void returnsRevisionMetadataAndSoftDeletedEntitySnapshots() {
        TestEntity deletedEntity = new TestEntity(Instant.parse("2026-11-30T00:00:00Z"));
        DefaultRevisionEntity revisionEntity = new DefaultRevisionEntity();
        revisionEntity.setId(3);
        revisionEntity.setTimestamp(1_700_000_000_000L);

        EnversAuditService service = new EnversAuditService((entityType, entityId) -> {
            assertThat(entityType).isEqualTo(TestEntity.class);
            assertThat(entityId).isEqualTo(7);
            return Collections.singletonList(
                    new Object[]{deletedEntity, revisionEntity, RevisionType.MOD});
        });

        List<AuditRevision<TestEntity>> revisions = service.getRevisions(TestEntity.class, 7);

        assertThat(revisions).hasSize(1);
        assertThat(revisions.get(0).revisionNumber()).isEqualTo(3);
        assertThat(revisions.get(0).revisionDate()).isEqualTo(Instant.ofEpochMilli(1_700_000_000_000L));
        assertThat(revisions.get(0).revisionType()).isEqualTo(RevisionType.MOD);
        assertThat(revisions.get(0).entity().deletedAt()).isNotNull();
    }

    private record TestEntity(Instant deletedAt) {
    }
}
