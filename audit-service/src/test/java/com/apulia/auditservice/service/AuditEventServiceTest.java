package com.apulia.auditservice.service;

import com.apulia.auditservice.web.dto.AuditEventResponse;
import com.microservice.securityaudit.SecurityAuditEvent;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitari di AuditEventService.
 *
 * <p>MongoOperations e' mockato: nessun database reale e' richiesto, quindi i
 * test girano senza infrastruttura esterna.</p>
 */
class AuditEventServiceTest {

    @Test
    void searchReturnsPageOfEventsSortedByOccurredAtDesc() {
        MongoOperations mongo = mock(MongoOperations.class);
        SecurityAuditEvent e1 = new SecurityAuditEvent(
                "1", "LOGIN_SUCCESS", Instant.parse("2026-01-01T10:00:00Z"),
                "alice", 1, "/auth/login", "POST");
        SecurityAuditEvent e2 = new SecurityAuditEvent(
                "2", "LOGIN_SUCCESS", Instant.parse("2026-01-02T10:00:00Z"),
                "alice", 1, "/auth/login", "POST");
        List<SecurityAuditEvent> events = List.of(e2, e1);

        when(mongo.count(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(2L);
        when(mongo.find(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(events);

        AuditEventService service = new AuditEventService(mongo);
        var page = service.search("LOGIN_SUCCESS", "alice", null, null, 0, 20);

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent().get(0).eventType()).isEqualTo("LOGIN_SUCCESS");
        assertThat(page.getContent().get(0).username()).isEqualTo("alice");
        // Ordinato per occurredAt decrescente: il piu' recente viene prima.
        assertThat(page.getContent().get(0).occurredAt())
                .isEqualTo(Instant.parse("2026-01-02T10:00:00Z"));
        assertThat(page.getContent().get(1).occurredAt())
                .isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));

        verify(mongo).count(any(Query.class), eq(SecurityAuditEvent.class));
        verify(mongo).find(any(Query.class), eq(SecurityAuditEvent.class));
    }

    @Test
    void searchWithNoFiltersReturnsAllEvents() {
        MongoOperations mongo = mock(MongoOperations.class);
        when(mongo.count(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(0L);
        when(mongo.find(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(List.of());

        AuditEventService service = new AuditEventService(mongo);
        var page = service.search(null, null, null, null, 0, 20);

        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void searchMapsEventToResponseWithoutExposingSensitiveData() {
        MongoOperations mongo = mock(MongoOperations.class);
        SecurityAuditEvent event = new SecurityAuditEvent(
                "9", "ACCESS_DENIED", Instant.parse("2026-01-03T12:00:00Z"),
                "bob", null, "/book/7/DELETE", "DELETE");
        when(mongo.count(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(1L);
        when(mongo.find(any(Query.class), eq(SecurityAuditEvent.class))).thenReturn(List.of(event));

        AuditEventService service = new AuditEventService(mongo);
        var page = service.search(null, null, null, null, 0, 20);

        AuditEventResponse dto = page.getContent().get(0);
        assertThat(dto.id()).isEqualTo("9");
        assertThat(dto.eventType()).isEqualTo("ACCESS_DENIED");
        assertThat(dto.username()).isEqualTo("bob");
        assertThat(dto.userId()).isNull();
        assertThat(dto.requestPath()).isEqualTo("/book/7/DELETE");
        assertThat(dto.httpMethod()).isEqualTo("DELETE");
        assertThat(dto.occurredAt()).isEqualTo(Instant.parse("2026-01-03T12:00:00Z"));
    }
}
