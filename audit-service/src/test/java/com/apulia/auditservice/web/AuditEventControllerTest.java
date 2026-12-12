package com.apulia.auditservice.web;

import com.apulia.auditservice.service.AuditEventService;
import com.apulia.auditservice.web.dto.AuditEventResponse;
import com.microservice.securityaudit.SecurityAuditEvent;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test del controller di ricerca eventi di audit (E2).
 *
 * <p>MockMvc standalone con {@link AuditEventService} reale e {@link
 * MongoOperations} mockata (interfaccia, quindi instrumentabile anche su JDK
 * superiori al 24). Nessun contesto Spring e nessuna infrastruttura esterna
 * sono richiesti. La protezione ADMIN e' applicata da
 * {@link com.apulia.auditservice.config.SecurityConfig} a runtime e dal
 * gateway a monte.</p>
 */
class AuditEventControllerTest {

    @Test
    void searchReturnsEventsPage() throws Exception {
        MongoOperations mongoOperations = mock(MongoOperations.class);
        SecurityAuditEvent event = new SecurityAuditEvent(
                "1", "LOGIN_SUCCESS", Instant.parse("2026-01-02T10:00:00Z"),
                "alice", 1, "/auth/login", "POST");
        when(mongoOperations.count(any(Query.class), eq(SecurityAuditEvent.class)))
                .thenReturn(1L);
        when(mongoOperations.find(any(Query.class), eq(SecurityAuditEvent.class)))
                .thenReturn(List.of(event));

        AuditEventService auditEventService = new AuditEventService(mongoOperations);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new AuditEventController(auditEventService)).build();

        mockMvc.perform(get("/audit/events")
                        .param("eventType", "LOGIN_SUCCESS")
                        .param("username", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("1"))
                .andExpect(jsonPath("$.content[0].eventType").value("LOGIN_SUCCESS"))
                .andExpect(jsonPath("$.content[0].username").value("alice"))
                .andExpect(jsonPath("$.content[0].requestPath").value("/auth/login"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
