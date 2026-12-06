package com.apulia.apigateway.config;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro di tracing per l'API Gateway: legge e propaga gli header B3 (traceId/spanId)
 * su tutte le route inoltrate (Fase D2).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TracingGlobalFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "x-b3-traceid";
    private static final String SPAN_ID_HEADER = "x-b3-spanid";
    private static final String MDC_TRACE_ID = "traceId";
    private static final String MDC_SPAN_ID = "spanId";

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
        String spanId = exchange.getRequest().getHeaders().getFirst(SPAN_ID_HEADER);
        boolean clear = false;
        if (traceId != null) {
            MDC.put(MDC_TRACE_ID, traceId);
            clear = true;
        }
        if (spanId != null) {
            MDC.put(MDC_SPAN_ID, spanId);
            clear = true;
        }
        try {
            exchange.getRequest().mutate()
                    .headers(headers -> {
                        if (traceId != null) {
                            headers.set(TRACE_ID_HEADER, traceId);
                        }
                        if (spanId != null) {
                            headers.set(SPAN_ID_HEADER, spanId);
                        }
                    })
                    .build();
            return chain.filter(exchange);
        } finally {
            if (clear) {
                MDC.remove(MDC_TRACE_ID);
                MDC.remove(MDC_SPAN_ID);
            }
        }
    }
}
