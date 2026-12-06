package com.apulia.apigateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro di request-logging per l'API Gateway: registra metodo, path, status,
 * latenza, userId e traceId per ogni richiesta inoltrata (Fase D3).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RequestLoggingGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger logger = LoggerFactory.getLogger(RequestLoggingGlobalFilter.class);

    private static final String MDC_METHOD = "method";
    private static final String MDC_PATH = "path";
    private static final String MDC_STATUS = "status";
    private static final String MDC_LATENCY = "latencyMs";

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        MDC.put(MDC_METHOD, exchange.getRequest().getMethod().name());
        MDC.put(MDC_PATH, exchange.getRequest().getURI().getPath());
        long startTime = System.currentTimeMillis();
        return chain.filter(exchange).doAfterTerminate(() -> {
            long latency = System.currentTimeMillis() - startTime;
            MDC.put(MDC_STATUS, String.valueOf(exchange.getResponse().getStatusCode().value()));
            MDC.put(MDC_LATENCY, String.valueOf(latency));
            try {
                logger.info("request completed");
            } finally {
                MDC.remove(MDC_METHOD);
                MDC.remove(MDC_PATH);
                MDC.remove(MDC_STATUS);
                MDC.remove(MDC_LATENCY);
            }
        });
    }
}
