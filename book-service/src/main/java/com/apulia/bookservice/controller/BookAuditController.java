package com.apulia.bookservice.controller;

import com.apulia.bookservice.dto.BookAuditSnapshot;
import com.apulia.bookservice.model.Book;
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
@RequestMapping("/book/{id}/revisions")
public class BookAuditController {

    private final EnversAuditService enversAuditService;

    public BookAuditController(EnversAuditService enversAuditService) {
        this.enversAuditService = enversAuditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditRevision<BookAuditSnapshot>>> getBookRevisions(
            @PathVariable Integer id) {
        List<AuditRevision<BookAuditSnapshot>> revisions = enversAuditService
                .getRevisions(Book.class, id)
                .stream()
                .map(revision -> new AuditRevision<>(
                        revision.revisionNumber(),
                        revision.revisionDate(),
                        revision.revisionType(),
                        BookAuditSnapshot.from(revision.entity())))
                .toList();
        return ResponseEntity.ok(revisions);
    }
}
