package com.apulia.memberservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Legge gli header B3 (traceId/spanId) in ingresso dalla richiesta HTTP e li
 * popola nel MDC, cosi' che i log JSON (Fase D1) contengano i campi di tracing
 * e l'interceptor di uscita possa propagarli ai servizi downstream (Fase D2).
 */
public class TracingFilter extends OncePerRequestFilter {

    private static final String TRACE_ID_HEADER = "x-b3-traceid";
    private static final String SPAN_ID_HEADER = "x-b3-spanid";
    private static final String MDC_TRACE_ID = "traceId";
    private static final String MDC_SPAN_ID = "spanId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String traceId = request.getHeader(TRACE_ID_HEADER);
        String spanId = request.getHeader(SPAN_ID_HEADER);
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
            filterChain.doFilter(request, response);
        } finally {
            if (clear) {
                MDC.remove(MDC_TRACE_ID);
                MDC.remove(MDC_SPAN_ID);
            }
        }
    }
}
