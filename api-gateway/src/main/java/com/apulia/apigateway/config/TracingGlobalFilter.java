package com.apulia.apigateway.config;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro di tracing per l'API Gateway (Spring Cloud Gateway, reattivo).
 * Legge gli header B3 (traceId/spanId) in ingresso, li popola nel MDC per i log
 * JSON (Fase D1) e li propaga nella richiesta inoltrata ai servizi downstream
 * (Fase D2).
 */
@Component
public class TracingGlobalFilter extends AbstractGatewayFilterFactory<TracingGlobalFilter.Config> {

    private static final String TRACE_ID_HEADER = "x-b3-traceid";
    private static final String SPAN_ID_HEADER = "x-b3-spanid";
    private static final String MDC_TRACE_ID = "traceId";
    private static final String MDC_SPAN_ID = "spanId";

    public TracingGlobalFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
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
                // Propaga gli header B3 alla richiesta downstream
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
        };
    }

    public static class Config {
    }
}
