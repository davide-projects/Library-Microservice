package com.apulia.memberservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro di request-logging: registra metodo, path, status, latenza, userId e traceId
 * per ogni richiesta HTTP del member-service (Fase D3).
 */
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(RequestLoggingFilter.class);

    private static final String MDC_METHOD = "method";
    private static final String MDC_PATH = "path";
    private static final String MDC_STATUS = "status";
    private static final String MDC_LATENCY = "latencyMs";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long startTime = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long latency = System.currentTimeMillis() - startTime;
            MDC.put(MDC_METHOD, request.getMethod());
            MDC.put(MDC_PATH, request.getRequestURI());
            MDC.put(MDC_STATUS, String.valueOf(response.getStatus()));
            MDC.put(MDC_LATENCY, String.valueOf(latency));
            try {
                logger.info("request completed");
            } finally {
                MDC.remove(MDC_METHOD);
                MDC.remove(MDC_PATH);
                MDC.remove(MDC_STATUS);
                MDC.remove(MDC_LATENCY);
            }
        }
    }
}
