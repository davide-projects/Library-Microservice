package com.apulia.loanservice.dto;

import com.apulia.loanservice.model.Loan;

import java.time.Instant;
import java.time.LocalDate;

public record LoanAuditSnapshot(
        Integer id,
        Integer bookId,
        Integer memberId,
        LocalDate loanDate,
        LocalDate returnDate,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy,
        Instant deletedAt) {

    public static LoanAuditSnapshot from(Loan loan) {
        return new LoanAuditSnapshot(
                loan.getId(),
                loan.getBookId(),
                loan.getMemberId(),
                loan.getLoanDate(),
                loan.getReturnDate(),
                loan.getCreatedAt(),
                loan.getUpdatedAt(),
                loan.getCreatedBy(),
                loan.getUpdatedBy(),
                loan.getDeletedAt());
    }
}
