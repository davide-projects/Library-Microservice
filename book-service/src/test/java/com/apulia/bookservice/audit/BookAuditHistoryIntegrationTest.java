package com.apulia.bookservice.audit;

import com.apulia.bookservice.model.Book;
import com.apulia.bookservice.repository.BookRepository;
import com.microservice.audit.AuditAutoConfiguration;
import com.microservice.audit.AuditRevision;
import com.microservice.audit.EnversAuditService;
import com.microservice.identity.IdentityResolver;
import jakarta.persistence.EntityManager;
import org.hibernate.envers.RevisionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.config.import=optional:configserver:",
        "spring.cloud.config.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:book-audit-history;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@Import({AuditAutoConfiguration.class, BookAuditHistoryIntegrationTest.AuditTestConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BookAuditHistoryIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EnversAuditService enversAuditService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void softDeleteCreatesAnAdminReadableEnversRevision() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        Integer bookId = transaction.execute(status -> {
            Book book = new Book("Title", "Author", "Publisher");
            Book savedBook = bookRepository.saveAndFlush(book);
            assertThat(savedBook.getCreatedAt()).isNotNull();
            assertThat(savedBook.getUpdatedAt()).isNotNull();
            assertThat(savedBook.getCreatedBy()).isEqualTo("system");
            assertThat(savedBook.getUpdatedBy()).isEqualTo("system");
            return savedBook.getId();
        });

        transaction.executeWithoutResult(status -> {
            Book book = entityManager.find(Book.class, bookId);
            book.markDeleted();
            entityManager.flush();
        });

        List<AuditRevision<Book>> revisions = transaction.execute(
                status -> enversAuditService.getRevisions(Book.class, bookId));
        List<Book> visibleBooks = transaction.execute(
                status -> bookRepository.findAllForVisibility(false));
        List<Book> allBooks = transaction.execute(
                status -> bookRepository.findAllForVisibility(true));

        assertThat(revisions).hasSize(2);
        assertThat(revisions.get(0).revisionType()).isEqualTo(RevisionType.ADD);
        assertThat(revisions.get(1).revisionType()).isEqualTo(RevisionType.MOD);
        assertThat(revisions.get(1).entity().getDeletedAt()).isNotNull();
        assertThat(revisions.get(1).entity().getUpdatedAt()).isNotNull();
        assertThat(revisions.get(1).entity().getUpdatedBy()).isEqualTo("system");
        assertThat(visibleBooks).isEmpty();
        assertThat(allBooks).extracting(Book::getId).containsExactly(bookId);
    }

    @TestConfiguration
    static class AuditTestConfiguration {

        @Bean
        IdentityResolver identityResolver() {
            return Optional::empty;
        }
    }
}
