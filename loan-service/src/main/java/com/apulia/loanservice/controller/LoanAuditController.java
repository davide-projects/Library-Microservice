package com.apulia.loanservice.controller;

import com.apulia.loanservice.dto.LoanAuditSnapshot;
import com.apulia.loanservice.model.Loan;
import com.microservice.audit.AuditRevision;
import com.microservice.audit.EnversAuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/loans/{id}/revisions")
public class LoanAuditController {

    private final EnversAuditService enversAuditService;

    public LoanAuditController(EnversAuditService enversAuditService) {
        this.enversAuditService = enversAuditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditRevision<LoanAuditSnapshot>>> getLoanRevisions(
            @PathVariable Integer id) {
        List<AuditRevision<LoanAuditSnapshot>> revisions = enversAuditService
                .getRevisions(Loan.class, id)
                .stream()
                .map(revision -> new AuditRevision<>(
                        revision.revisionNumber(),
                        revision.revisionDate(),
                        revision.revisionType(),
                        LoanAuditSnapshot.from(revision.entity())))
                .toList();
        return ResponseEntity.ok(revisions);
    }
}
