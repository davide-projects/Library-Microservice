package com.microservice.audit;

import com.microservice.identity.Identity;
import com.microservice.identity.IdentityResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityAuditorAwareTest {

    private static IdentityResolver resolver(Optional<Identity> identity) {
        return () -> identity;
    }

    @Test
    void authenticatedRequestIsAuditedWithTheUsername() {
        Identity identity = new Identity(7L, "mario.rossi", List.of("ROLE_USER"));

        assertThat(new SecurityAuditorAware(resolver(Optional.of(identity))).getCurrentAuditor())
                .contains("mario.rossi");
    }

    @Test
    void anonymousRequestFallsBackToTheSystemAuditor() {
        assertThat(new SecurityAuditorAware(resolver(Optional.empty())).getCurrentAuditor())
                .contains(SecurityAuditorAware.SYSTEM_AUDITOR);
    }

    @Test
    void theResolverIsMandatory() {
        assertThatThrownBy(() -> new SecurityAuditorAware(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("identityResolver");
    }
}
