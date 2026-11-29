package com.apulia.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class SecurityConfig {

    private final JwtProperties properties;

    public SecurityConfig(JwtProperties properties) {
        this.properties = properties;
    }

    /**
     * Resource server JWT del gateway: decodifica/valida l'access token HMAC HS256
     * emesso da auth-service (issuer {@code auth-service}, claim {@code uid} e {@code roles}).
     */
    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder() {
        SecretKey key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
        return token -> Mono.fromCallable(() -> {
            Jws<Claims> jws = Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            Claims claims = jws.getPayload();
            Instant issuedAt = claims.getIssuedAt() != null ? claims.getIssuedAt().toInstant() : Instant.now();
            Instant expiresAt = claims.getExpiration() != null ? claims.getExpiration().toInstant() : Instant.now().plusSeconds(properties.getExpiration());
            Map<String, Object> headers = new LinkedHashMap<>();
            headers.put("alg", String.valueOf(jws.getHeader().get("alg")));
            Map<String, Object> claimMap = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : claims.entrySet()) {
                claimMap.put(entry.getKey(), entry.getValue());
            }
            return new Jwt(token, issuedAt, expiresAt, headers, claimMap);
        });
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers("/actuator/**").permitAll()
                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.authenticationManager(new JwtReactiveAuthenticationManager(reactiveJwtDecoder()))));
        return http.build();
    }
}
