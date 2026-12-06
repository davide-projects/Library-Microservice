package com.apulia.apigateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RequestLoggingGlobalFilterTest {

    private RequestLoggingGlobalFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RequestLoggingGlobalFilter();
        MDC.clear();
    }

    @Test
    void popolaMDC_conCampiRichiesta() {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        java.net.URI uri = java.net.URI.create("/book");
        when(request.getMethod()).thenReturn(org.springframework.http.HttpMethod.POST);
        when(request.getURI()).thenReturn(uri);
        when(exchange.getRequest()).thenReturn(request);
        when(exchange.getResponse()).thenReturn(response);
        when(response.getStatusCode()).thenReturn(org.springframework.http.HttpStatus.CREATED);

        final String[] capturedMethod = new String[1];
        final String[] capturedPath = new String[1];
        final String[] capturedStatus = new String[1];
        final String[] capturedLatency = new String[1];
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(exchange)).thenAnswer(invocation -> {
            capturedMethod[0] = MDC.get("method");
            capturedPath[0] = MDC.get("path");
            capturedStatus[0] = MDC.get("status");
            capturedLatency[0] = MDC.get("latencyMs");
            return Mono.empty();
        });

        filter.filter(exchange, chain).block();

        assertThat(capturedMethod[0]).isEqualTo("POST");
        assertThat(capturedPath[0]).isEqualTo("/book");
        assertThat(MDC.get("method")).isNull();
        assertThat(MDC.get("path")).isNull();
        assertThat(MDC.get("status")).isNull();
        assertThat(MDC.get("latencyMs")).isNull();
    }

    @Test
    void pulisceMDC_dopoEsecuzione() {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(request.getMethod()).thenReturn(org.springframework.http.HttpMethod.GET);
        when(request.getURI()).thenReturn(java.net.URI.create("/"));
        when(exchange.getRequest()).thenReturn(request);
        when(exchange.getResponse()).thenReturn(response);
        when(response.getStatusCode()).thenReturn(org.springframework.http.HttpStatus.OK);

        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        assertThat(MDC.get("method")).isNull();
        assertThat(MDC.get("path")).isNull();
        assertThat(MDC.get("status")).isNull();
        assertThat(MDC.get("latencyMs")).isNull();
    }
}
