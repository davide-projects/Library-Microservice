package com.apulia.auditservice.web;

import com.apulia.auditservice.service.AuditEventService;
import com.apulia.auditservice.web.dto.AuditEventResponse;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Endpoint di ricerca degli eventi di audit (E2).
 *
 * <p>Solo traduzione HTTP: la logica di ricerca vive in {@link AuditEventService}.
 * L'endpoint e' riservato al ruolo ADMIN (protezione applicata in
 * {@link SecurityConfig}); il gateway valida il JWT prima di instradare.</p>
 */
@RestController
@RequestMapping("/audit")
public class AuditEventController {

    private final AuditEventService auditEventService;

    public AuditEventController(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    /**
     * Cerca eventi di audit con filtri opzionali.
     *
     * <p>Parametri: {@code eventType}, {@code username}, {@code from},
     * {@code to} (ISO-8601), {@code page}, {@code size}. Risultato ordinato per
     * data decrescente (piu' recente prima).</p>
     */
    @GetMapping("/events")
    public ResponseEntity<Page<AuditEventResponse>> search(
            @RequestParam(value = "eventType", required = false) String eventType,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(value = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        Page<AuditEventResponse> result = auditEventService.search(
                eventType, username, from, to, page, size);
        return ResponseEntity.ok(result);
    }
}
