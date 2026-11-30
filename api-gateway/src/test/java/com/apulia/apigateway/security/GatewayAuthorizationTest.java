package com.apulia.apigateway.security;

import com.apulia.apigateway.ratelimit.RateLimiterConfig;
import com.microservice.securityaudit.SecurityAuditRecorder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * B6: verifica delle risposte 401/403/200 e della scadenza del token sul resource server
 * del gateway. I test usano un controller locale: non viene eseguito il routing verso i
 * servizi downstream, quindi la risposta dipende solo dalla catena di sicurezza.
 */
@WebFluxTest(controllers = GatewayAuthorizationTest.TestController.class)
@Import({SecurityConfig.class, IdentityConfig.class, RateLimiterConfig.class,
        GatewayAuthorizationTest.TestJwtConfig.class, GatewayAuthorizationTest.TestController.class})
class GatewayAuthorizationTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";
    private static final String ISSUER = "auth-service";
    private static final String BEARER = "Bearer ";

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private SecurityAuditRecorder securityAuditRecorder;

    @TestConfiguration
    static class TestJwtConfig {

        @Bean
        SecurityAuditRecorder securityAuditRecorder() {
            return mock(SecurityAuditRecorder.class);
        }

        @Bean
        JwtProperties jwtProperties() {
            JwtProperties properties = new JwtProperties();
            properties.setSecret(SECRET);
            properties.setIssuer(ISSUER);
            return properties;
        }
    }

    @RestController
    static class TestController {

        @GetMapping("/book")
        Mono<ResponseEntity<String>> list() {
            return Mono.just(ResponseEntity.ok("catalog"));
        }

        @PostMapping("/book")
        Mono<ResponseEntity<String>> create() {
            return Mono.just(ResponseEntity.ok("created"));
        }
    }

    @Test
    void richiestaSenzaTokenRiceve401() {
        webTestClient.get()
                .uri("/book")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
    }

    @Test
    void ruoloInsufficienteRiceve403AndIsAudited() {
        webTestClient.post()
                .uri("/book")
                .header(HttpHeaders.AUTHORIZATION, BEARER + validToken("ROLE_USER"))
                .exchange()
                .expectStatus().isForbidden();

        verify(securityAuditRecorder).recordAccessDenied("test-user", "/book", "POST");
    }

    @Test
    void revisionsAreAdminOnly() {
        webTestClient.get()
                .uri("/book/1/revisions")
                .header(HttpHeaders.AUTHORIZATION, BEARER + validToken("ROLE_USER"))
                .exchange()
                .expectStatus().isForbidden();

        verify(securityAuditRecorder).recordAccessDenied(
                "test-user", "/book/1/revisions", "GET");
    }

    @Test
    void ruoloCorrettoRiceve200() {
        webTestClient.post()
                .uri("/book")
                .header(HttpHeaders.AUTHORIZATION, BEARER + validToken("ROLE_ADMIN"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).value(body -> assertThat(body).isEqualTo("created"));
    }

    @Test
    void tokenScadutoRiceve401() {
        Instant now = Instant.now();
        String expired = token("ROLE_ADMIN", now.minusSeconds(120), now.minusSeconds(60));

        webTestClient.get()
                .uri("/book")
                .header(HttpHeaders.AUTHORIZATION, BEARER + expired)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueMatches(HttpHeaders.WWW_AUTHENTICATE, "Bearer.*");
    }

    private static String validToken(String role) {
        Instant now = Instant.now();
        return token(role, now, now.plusSeconds(300));
    }

    private static String token(String role, Instant issuedAt, Instant expiresAt) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("test-user")
                .issuer(ISSUER)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .claim("typ", "ACCESS")
                .claim("uid", 1L)
                .claim("roles", List.of(role))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
