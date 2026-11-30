package com.apulia.memberservice.controller;

import com.apulia.memberservice.dto.MemberAuditSnapshot;
import com.apulia.memberservice.model.Member;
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
@RequestMapping("/members/{id}/revisions")
public class MemberAuditController {

    private final EnversAuditService enversAuditService;

    public MemberAuditController(EnversAuditService enversAuditService) {
        this.enversAuditService = enversAuditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditRevision<MemberAuditSnapshot>>> getMemberRevisions(
            @PathVariable Integer id) {
        List<AuditRevision<MemberAuditSnapshot>> revisions = enversAuditService
                .getRevisions(Member.class, id)
                .stream()
                .map(revision -> new AuditRevision<>(
                        revision.revisionNumber(),
                        revision.revisionDate(),
                        revision.revisionType(),
                        MemberAuditSnapshot.from(revision.entity())))
                .toList();
        return ResponseEntity.ok(revisions);
    }
}
