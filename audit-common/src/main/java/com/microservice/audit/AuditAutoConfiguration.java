package com.microservice.audit;

import com.microservice.identity.IdentityAutoConfiguration;
import com.microservice.identity.IdentityResolver;
import jakarta.persistence.EntityManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.hibernate.envers.AuditReaderFactory;

/**
 * Enables JPA auditing for every service that puts {@code audit-common} on the classpath.
 *
 * <p>Nothing has to be annotated in the services: the dependency provides both the
 * {@link AuditingEntityListener} wiring and the {@link AuditorAware} backed by the request
 * identity. The bean can be replaced by declaring another {@code AuditorAware}.</p>
 */
@AutoConfiguration(after = {HibernateJpaAutoConfiguration.class, IdentityAutoConfiguration.class})
@ConditionalOnClass({AuditingEntityListener.class, EntityManager.class})
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(AuditorAware.class)
    public AuditorAware<String> auditorAware(IdentityResolver identityResolver) {
        return new SecurityAuditorAware(identityResolver);
    }

    @Bean
    @ConditionalOnClass(AuditReaderFactory.class)
    @ConditionalOnMissingBean
    public EnversAuditService enversAuditService(EntityManager entityManager) {
        return new EnversAuditService(entityManager);
    }
}
