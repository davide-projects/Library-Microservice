package com.apulia.apigateway.security;

import com.microservice.securityaudit.SecurityAuditRecorder;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SecurityAuditGlobalFilterTest {

    @Test
    void downstreamForbiddenResponseIsAudited() {
        SecurityAuditRecorder recorder = mock(SecurityAuditRecorder.class);
        SecurityAuditGlobalFilter filter = new SecurityAuditGlobalFilter(recorder);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/loans/42").build());
        GatewayFilterChain chain = currentExchange -> {
            currentExchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return Mono.empty();
        };

        filter.filter(exchange, chain)
                .then(exchange.getResponse().setComplete())
                .block();

        verify(recorder).recordAccessDenied("anonymous", "/loans/42", "GET");
    }
}
