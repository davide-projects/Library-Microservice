package com.apulia.auditservice.service;

import com.apulia.auditservice.web.dto.AuditEventResponse;
import com.microservice.securityaudit.SecurityAuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Servizio di ricerca degli eventi di audit su MongoDB.
 *
 * <p>Costruisce una query dinamica sui filtri opzionali (tipo evento, utente,
 * intervallo di tempo) e restituisce i risultati ordinati per data decrescente,
 * impaginati. Gli eventi sono append-only: non vengono mai modificati né
 * cancellati da questo servizio.</p>
 */
@Service
public class AuditEventService {

    private final MongoOperations mongoOperations;

    public AuditEventService(MongoOperations mongoOperations) {
        this.mongoOperations = mongoOperations;
    }

    public Page<AuditEventResponse> search(String eventType, String username,
                                           Instant from, Instant to, int page, int size) {

        List<Criteria> filters = new ArrayList<>();
        if (eventType != null && !eventType.isBlank()) {
            filters.add(Criteria.where("eventType").is(eventType));
        }
        if (username != null && !username.isBlank()) {
            filters.add(Criteria.where("username").is(username));
        }
        List<Criteria> dateParts = new ArrayList<>();
        if (from != null) {
            dateParts.add(Criteria.where("occurredAt").gte(from));
        }
        if (to != null) {
            dateParts.add(Criteria.where("occurredAt").lte(to));
        }
        if (!dateParts.isEmpty()) {
            filters.add(new Criteria().andOperator(dateParts.toArray(new Criteria[0])));
        }

        Criteria criteria = filters.isEmpty()
                ? new Criteria()
                : new Criteria().andOperator(filters.toArray(new Criteria[0]));

        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "occurredAt"));

        long total = mongoOperations.count(Query.query(criteria), SecurityAuditEvent.class);
        List<SecurityAuditEvent> found = mongoOperations.find(
                Query.query(criteria).with(pageable), SecurityAuditEvent.class);

        List<AuditEventResponse> content = found.stream()
                .map(this::toResponse)
                .toList();

        return new PageImpl<>(content, pageable, total);
    }

    private AuditEventResponse toResponse(SecurityAuditEvent event) {
        return new AuditEventResponse(
                event.id(),
                event.eventType(),
                event.occurredAt(),
                event.username(),
                event.userId(),
                event.requestPath(),
                event.httpMethod()
        );
    }
}
