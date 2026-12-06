package com.apulia.bookservice.client;

import com.apulia.bookservice.config.TracingPropagationInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

/**
 * Client REST del loan-service usato dal book-service per verificare prestiti attivi.
 */
@Component
public class HttpLoanServiceClient implements LoanServiceClient {

    private final RestTemplate restTemplate;
    private final String loanServiceUrl;

    public HttpLoanServiceClient(
            RestTemplateBuilder builder,
            @Value("${microservices.loan-service.url}") String loanServiceUrl) {
        this.loanServiceUrl = loanServiceUrl;
        ClientHttpRequestInterceptor bearerTokenForwardingInterceptor = (request, body, execution) -> {
            RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletAttributes) {
                String authorization = servletAttributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization != null && !authorization.isBlank()) {
                    request.getHeaders().set(HttpHeaders.AUTHORIZATION, authorization);
                }
            }
            return execution.execute(request, body);
        };
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(2))
                .readTimeout(Duration.ofSeconds(3))
                .additionalInterceptors(bearerTokenForwardingInterceptor, new TracingPropagationInterceptor())
                .build();
    }

    @Override
    public boolean hasActiveLoan(Integer bookId) {
        Boolean result = restTemplate.getForObject(
                loanServiceUrl + "/active/" + bookId, Boolean.class);
        if (result == null) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Loan service returned an empty response");
        }
        return result;
    }
}
