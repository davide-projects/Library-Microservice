package com.apulia.auditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * audit-service.
 *
 * <p>Espone endpoint di ricerca sugli eventi di audit (documenti MongoDB
 * append-only prodotti da {@code security-audit}). L'accesso e' riservato
 * al ruolo ADMIN.</p>
 *
 * <p>{@link UserDetailsServiceAutoConfiguration} e' esclusa: il servizio e'
 * stateless e raggiunto solo tramite il gateway, che valida già il JWT.</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class AuditServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }
}
