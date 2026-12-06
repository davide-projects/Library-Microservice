package com.apulia.loanservice.config;

import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * Propaga traceId e spanId (formato B3) dal MDC della richiesta corrente
 * alle chiamate REST in uscita verso book-service e member-service.
 * Il MDC e' popolato dal filtro {@link TracingFilter} che legge gli header
 * B3 in ingresso dal gateway (Fase D2).
 */
public class TracingPropagationInterceptor implements ClientHttpRequestInterceptor {

    private static final String TRACE_ID = "x-b3-traceid";
    private static final String SPAN_ID = "x-b3-spanid";

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        String traceId = MDC.get("traceId");
        String spanId = MDC.get("spanId");
        if (traceId != null) {
            request.getHeaders().set(TRACE_ID, traceId);
        }
        if (spanId != null) {
            request.getHeaders().set(SPAN_ID, spanId);
        }
        return execution.execute(request, body);
    }
}
