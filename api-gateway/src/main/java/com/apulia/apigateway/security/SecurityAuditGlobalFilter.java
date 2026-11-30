package com.apulia.apigateway.security;

import com.microservice.securityaudit.SecurityAuditRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.security.Principal;

@Component
public class SecurityAuditGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityAuditGlobalFilter.class);

    private final SecurityAuditRecorder securityAuditRecorder;

    public SecurityAuditGlobalFilter(SecurityAuditRecorder securityAuditRecorder) {
        this.securityAuditRecorder = securityAuditRecorder;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        exchange.getResponse().beforeCommit(() -> {
            if (exchange.getResponse().getStatusCode() != HttpStatus.FORBIDDEN) {
                return Mono.<Void>empty();
            }
            return exchange.getPrincipal()
                    .map(Principal::getName)
                    .defaultIfEmpty("anonymous")
                    .flatMap(username -> Mono.fromRunnable(() -> securityAuditRecorder.recordAccessDenied(
                                    username,
                                    exchange.getRequest().getPath().value(),
                                    exchange.getRequest().getMethod().name()))
                            .subscribeOn(Schedulers.boundedElastic()))
                    .then()
                    .doOnError(error -> LOG.error(
                            "Failed to persist downstream access-denied security audit event: {}",
                            error.getClass().getSimpleName()));
        });
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
