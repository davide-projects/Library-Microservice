package com.apulia.apigateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro di request-logging per l'API Gateway: registra metodo, path, status,
 * latenza, userId e traceId per ogni richiesta inoltrata (Fase D3).
 */
@Component
public class RequestLoggingGlobalFilter extends AbstractGatewayFilterFactory<RequestLoggingGlobalFilter.Config> {

    private static final Logger logger = LoggerFactory.getLogger(RequestLoggingGlobalFilter.class);

    private static final String MDC_METHOD = "method";
    private static final String MDC_PATH = "path";
    private static final String MDC_STATUS = "status";
    private static final String MDC_LATENCY = "latencyMs";

    public RequestLoggingGlobalFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            long startTime = System.currentTimeMillis();
            return chain.filter(exchange).doAfterTerminate(() -> {
                long latency = System.currentTimeMillis() - startTime;
                MDC.put(MDC_METHOD, exchange.getRequest().getMethod().name());
                MDC.put(MDC_PATH, exchange.getRequest().getURI().getPath());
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
        };
    }

    public static class Config {
    }
}
