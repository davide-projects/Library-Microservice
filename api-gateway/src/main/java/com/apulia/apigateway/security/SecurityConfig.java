package com.apulia.apigateway.security;

import com.microservice.securityaudit.SecurityAuditRecorder;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.security.Principal;

@Configuration
public class SecurityConfig {

    private static final String CLAIM_TYPE = "typ";
    private static final String CLAIM_ROLES = "roles";
    private static final String ACCESS_TOKEN_TYPE = "ACCESS";
    private static final String HMAC_ALGORITHM = "HS256";
    private static final Logger LOG = LoggerFactory.getLogger(SecurityConfig.class);

    private final JwtProperties properties;
    private final SecurityAuditRecorder securityAuditRecorder;

    public SecurityConfig(JwtProperties properties, SecurityAuditRecorder securityAuditRecorder) {
        this.properties = properties;
        this.securityAuditRecorder = securityAuditRecorder;
    }

    /**
     * Resource server JWT del gateway: valida l'access token HMAC HS256 emesso da auth-service
     * (issuer dal claim {@code iss}, tipo {@code typ=ACCESS}, firma verificata da jjwt, scadenza
     * {@code exp} e claim di emissione {@code iat} obbligatori).
     */
    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {
        SecretKey key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
        return token -> Mono.fromCallable(() -> {
            try {
                Jws<Claims> jws = Jwts.parser()
                        .verifyWith(key)
                        .requireIssuer(properties.getIssuer())
                        .require(CLAIM_TYPE, ACCESS_TOKEN_TYPE)
                        .build()
                        .parseSignedClaims(token);
                if (!HMAC_ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
                    throw new BadJwtException("Access token with an algorithm other than HS256: rejected");
                }
                Claims claims = jws.getPayload();

                Date issuedAt = claims.getIssuedAt();
                Date expiresAt = claims.getExpiration();
                if (issuedAt == null || expiresAt == null) {
                    throw new BadJwtException("Access token without iat or exp: rejected");
                }

                Map<String, Object> headers = new LinkedHashMap<>();
                headers.put("alg", String.valueOf(jws.getHeader().get("alg")));
                Map<String, Object> claimMap = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : claims.entrySet()) {
                    claimMap.put(entry.getKey(), entry.getValue());
                }
                return new Jwt(token, issuedAt.toInstant(), expiresAt.toInstant(), headers, claimMap);
            } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
                throw new BadJwtException("Invalid or expired access token");
            }
        });
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) throws Exception {
        JwtReactiveAuthenticationManager authenticationManager = new JwtReactiveAuthenticationManager(reactiveJwtDecoder());
        authenticationManager.setJwtAuthenticationConverter(jwtAuthenticationConverter());

        http
            .csrf(csrf -> csrf.disable())
            .exceptionHandling(exceptions -> exceptions
                    .accessDeniedHandler(accessDeniedHandler()))
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers("/actuator/health").permitAll()
                .pathMatchers("/auth/**").permitAll()
                .pathMatchers(HttpMethod.GET,
                        "/book/*/revisions",
                        "/members/*/revisions",
                        "/loans/*/revisions").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/book", "/book/**").hasAnyRole("ADMIN", "USER")
                .pathMatchers(HttpMethod.POST, "/book", "/book/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PUT, "/book", "/book/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/book", "/book/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/book", "/book/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/members", "/members/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.POST, "/members", "/members/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PUT, "/members", "/members/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/members", "/members/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/members", "/members/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/loans", "/loans/**").hasAnyRole("ADMIN", "USER")
                .pathMatchers(HttpMethod.POST, "/loans", "/loans/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PUT, "/loans", "/loans/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PATCH, "/loans", "/loans/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/loans", "/loans/**").hasRole("ADMIN")
                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.authenticationManager(authenticationManager)));
        return http.build();
    }

    private ServerAccessDeniedHandler accessDeniedHandler() {
        return (exchange, denied) -> exchange.getPrincipal()
                .map(Principal::getName)
                .defaultIfEmpty("anonymous")
                .flatMap(username -> Mono.fromRunnable(() -> securityAuditRecorder.recordAccessDenied(
                                username,
                                exchange.getRequest().getPath().value(),
                                exchange.getRequest().getMethod().name()))
                        .subscribeOn(Schedulers.boundedElastic())
                        .then(Mono.defer(() -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            return exchange.getResponse().setComplete();
                        }))
                        .onErrorResume(error -> {
                            LOG.error("Failed to persist access-denied security audit event: {}",
                                    error.getClass().getSimpleName());
                            exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
                            return exchange.getResponse().setComplete();
                        }));
    }

    /**
     * Converte il JWT gia' validato in un'Authentication i cui authority derivano dal claim
     * {@code roles} del token (formato Spring Security: {@code ROLE_ADMIN}, {@code ROLE_USER}).
     */
    private Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        JwtAuthenticationConverter delegate = new JwtAuthenticationConverter();
        delegate.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Object roles = jwt.getClaim(CLAIM_ROLES);
            if (roles instanceof Collection<?> roleValues) {
                for (Object roleValue : roleValues) {
                    if (roleValue instanceof String role) {
                        authorities.add(new SimpleGrantedAuthority(role));
                    }
                }
            }
            return authorities;
        });
        return new ReactiveJwtAuthenticationConverterAdapter(delegate);
    }
}
