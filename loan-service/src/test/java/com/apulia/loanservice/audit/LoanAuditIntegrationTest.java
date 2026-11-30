package com.apulia.loanservice.audit;

import com.apulia.loanservice.model.Loan;
import com.apulia.loanservice.repository.LoanRepository;
import com.microservice.audit.AuditAutoConfiguration;
import com.microservice.identity.IdentityResolver;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.Instant;
import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.config.import=optional:configserver:",
        "spring.cloud.config.enabled=false",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@Import({AuditAutoConfiguration.class, LoanAuditIntegrationTest.AuditTestConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class LoanAuditIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void auditingFieldsArePopulatedAndSoftDeletedLoansAreHiddenByDefault() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        Integer loanId = transaction.execute(status -> {
            Loan loan = loanRepository.saveAndFlush(
                    new Loan(3, 5, LocalDate.of(2026, 11, 30)));

            assertThat(loan.getCreatedAt()).isNotNull();
            assertThat(loan.getUpdatedAt()).isNotNull();
            assertThat(loan.getCreatedBy()).isEqualTo("system");
            assertThat(loan.getUpdatedBy()).isEqualTo("system");
            return loan.getId();
        });

        transaction.executeWithoutResult(status -> {
            Loan loan = entityManager.find(Loan.class, loanId);
            loan.markDeleted();
            entityManager.flush();
        });

        List<Loan> visibleLoans = transaction.execute(
                status -> loanRepository.findAllForVisibility(false));
        List<Loan> allLoans = transaction.execute(
                status -> loanRepository.findAllForVisibility(true));
        Instant deletedAt = transaction.execute(
                status -> entityManager.find(Loan.class, loanId).getDeletedAt());

        assertThat(visibleLoans).isEmpty();
        assertThat(allLoans)
                .extracting(Loan::getId)
                .containsExactly(loanId);
        assertThat(deletedAt).isNotNull();
    }

    @TestConfiguration
    static class AuditTestConfiguration {

        @Bean
        IdentityResolver identityResolver() {
            return Optional::empty;
        }
    }
}
