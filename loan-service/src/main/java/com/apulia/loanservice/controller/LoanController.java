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
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<Loan>> getAllLoans() {
        return ResponseEntity.ok(loanService.getAllLoans());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Loan> getLoanById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(loanService.getLoanById(id));
    }

    @GetMapping("/details")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<LoanDetailsDTO>> getLoanDetails() {
        return ResponseEntity.ok(loanService.getLoanDetails());
    }

    @GetMapping("/details/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<LoanDetailsDTO> getLoanDetailsById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(loanService.getLoanDetailsById(id));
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