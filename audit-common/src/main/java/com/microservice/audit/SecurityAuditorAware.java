package com.microservice.audit;

import com.microservice.identity.Identity;
import com.microservice.identity.IdentityResolver;
import org.springframework.data.domain.AuditorAware;

import java.util.Objects;
import java.util.Optional;

/**
 * Resolves the identity of the current request for Spring Data JPA auditing.
 * Falls back to {@link #SYSTEM_AUDITOR} when no authenticated identity is bound.
 */
public final class SecurityAuditorAware implements AuditorAware<String> {

    /** Author recorded when no identity is bound to the current thread. */
    public static final String SYSTEM_AUDITOR = "system";

    private final IdentityResolver identityResolver;

    public SecurityAuditorAware(IdentityResolver identityResolver) {
        this.identityResolver = Objects.requireNonNull(identityResolver, "identityResolver must not be null");
    }

    @Override
    public Optional<String> getCurrentAuditor() {
        String username = identityResolver.currentIdentity()
                .map(Identity::username)
                .orElse(SYSTEM_AUDITOR);
        return Optional.of(username);
    }
}
