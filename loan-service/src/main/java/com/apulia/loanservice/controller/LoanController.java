package com.apulia.loanservice.controller;

import com.apulia.loanservice.dto.LoanDetailsDTO;
import com.apulia.loanservice.dto.LoanRequestDTO;
import com.apulia.loanservice.model.Loan;
import com.apulia.loanservice.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or (!#p0 and hasRole('USER'))")
    public ResponseEntity<List<Loan>> getAllLoans(
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ResponseEntity.ok(loanService.getAllLoans(includeDeleted));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (!#p1 and hasRole('USER'))")
    public ResponseEntity<Loan> getLoanById(
            @PathVariable("id") Integer id,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ResponseEntity.ok(loanService.getLoanById(id, includeDeleted));
    }

    @GetMapping("/details")
    @PreAuthorize("hasRole('ADMIN') or (!#p0 and hasRole('USER'))")
    public ResponseEntity<List<LoanDetailsDTO>> getLoanDetails(
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ResponseEntity.ok(loanService.getLoanDetails(includeDeleted));
    }

    @GetMapping("/details/{id}")
    @PreAuthorize("hasRole('ADMIN') or (!#p1 and hasRole('USER'))")
    public ResponseEntity<LoanDetailsDTO> getLoanDetailsById(
            @PathVariable("id") Integer id,
            @RequestParam(defaultValue = "false") boolean includeDeleted) {
        return ResponseEntity.ok(loanService.getLoanDetailsById(id, includeDeleted));
    }

    @GetMapping("/active/{bookId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Boolean> hasActiveLoan(@PathVariable("bookId") Integer bookId) {
        return ResponseEntity.ok(loanService.hasActiveLoanForBook(bookId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Loan>> createLoans(@Valid @RequestBody LoanRequestDTO request) {
        List<Loan> created = loanService.createLoans(request);
        return ResponseEntity.created(URI.create("/loans")).body(created);
    }

    @PatchMapping("/{id}/return")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Loan> returnBook(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(loanService.returnBook(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteLoan(@PathVariable("id") Integer id) {
        loanService.deleteLoan(id);
        return ResponseEntity.noContent().build();
    }
}