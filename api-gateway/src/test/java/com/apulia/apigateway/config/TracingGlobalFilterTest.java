package com.apulia.apigateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TracingGlobalFilterTest {

    private TracingGlobalFilter filter;

    @BeforeEach
    void setUp() {
        filter = new TracingGlobalFilter();
        MDC.clear();
    }

    @Test
    void popolaMDC_conHeaderB3Presenti() {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder builder = mock(ServerHttpRequest.Builder.class);
        HttpHeaders headers = new HttpHeaders();
        headers.add("x-b3-traceid", "trace-g1");
        headers.add("x-b3-spanid", "span-g1");
        when(request.getHeaders()).thenReturn(headers);
        when(request.mutate()).thenReturn(builder);
        when(builder.headers(any(Consumer.class))).thenReturn(builder);
        when(builder.build()).thenReturn(request);
        when(exchange.getRequest()).thenReturn(request);
        when(exchange.getResponse()).thenReturn(mock(ServerHttpResponse.class));

        final String[] capturedTraceId = new String[1];
        final String[] capturedSpanId = new String[1];
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(exchange)).thenAnswer(invocation -> {
            capturedTraceId[0] = MDC.get("traceId");
            capturedSpanId[0] = MDC.get("spanId");
            return Mono.empty();
        });

        filter.filter(exchange, chain).block();

        assertThat(capturedTraceId[0]).isEqualTo("trace-g1");
        assertThat(capturedSpanId[0]).isEqualTo("span-g1");
        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("spanId")).isNull();
    }

    @Test
    void pulisceMDC_dopoEsecuzione() {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder builder = mock(ServerHttpRequest.Builder.class);
        HttpHeaders headers = new HttpHeaders();
        headers.add("x-b3-traceid", "trace-g1");
        when(request.getHeaders()).thenReturn(headers);
        when(request.mutate()).thenReturn(builder);
        when(builder.headers(any(Consumer.class))).thenReturn(builder);
        when(builder.build()).thenReturn(request);
        when(exchange.getRequest()).thenReturn(request);
        when(exchange.getResponse()).thenReturn(mock(ServerHttpResponse.class));

        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("spanId")).isNull();
    }
}
