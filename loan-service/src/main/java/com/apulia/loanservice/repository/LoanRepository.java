package com.apulia.loanservice.repository;

import com.apulia.loanservice.model.Loan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Integer> {

    @Query("SELECT loan FROM Loan loan WHERE (:includeDeleted = true OR loan.deletedAt IS NULL)")
    List<Loan> findAllForVisibility(@Param("includeDeleted") boolean includeDeleted);

    Optional<Loan> findByIdAndDeletedAtIsNull(Integer id);

    Optional<Loan> findByBookIdAndReturnDateIsNullAndDeletedAtIsNull(Integer bookId);
}
