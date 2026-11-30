package com.apulia.memberservice.audit;

import com.apulia.memberservice.model.Member;
import com.apulia.memberservice.repository.MemberRepository;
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
@Import({AuditAutoConfiguration.class, MemberAuditIntegrationTest.AuditTestConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class MemberAuditIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void auditingFieldsArePopulatedAndSoftDeletedMembersAreHiddenByDefault() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        Integer memberId = transaction.execute(status -> {
            Member member = memberRepository.saveAndFlush(
                    new Member("Mario", "Rossi", "Roma", "+393331234567"));

            assertThat(member.getCreatedAt()).isNotNull();
            assertThat(member.getUpdatedAt()).isNotNull();
            assertThat(member.getCreatedBy()).isEqualTo("system");
            assertThat(member.getUpdatedBy()).isEqualTo("system");
            return member.getId();
        });

        transaction.executeWithoutResult(status -> {
            Member member = entityManager.find(Member.class, memberId);
            member.markDeleted();
            entityManager.flush();
        });

        List<Member> visibleMembers = transaction.execute(
                status -> memberRepository.findAllForVisibility(false));
        List<Member> allMembers = transaction.execute(
                status -> memberRepository.findAllForVisibility(true));
        Instant deletedAt = transaction.execute(
                status -> entityManager.find(Member.class, memberId).getDeletedAt());

        assertThat(visibleMembers).isEmpty();
        assertThat(allMembers)
                .extracting(Member::getId)
                .containsExactly(memberId);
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
