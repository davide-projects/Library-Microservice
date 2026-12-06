package com.apulia.authservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class TracingFilterTest {

    private TracingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new TracingFilter();
        MDC.clear();
    }

    @Test
    void popolaMDC_conHeaderB3Presenti() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.addHeader("x-b3-traceid", "trace-abc");
        request.addHeader("x-b3-spanid", "span-def");
        MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] capturedTraceId = new String[1];
        final String[] capturedSpanId = new String[1];
        FilterChain chain = (ServletRequest req, ServletResponse resp) -> {
            capturedTraceId[0] = MDC.get("traceId");
            capturedSpanId[0] = MDC.get("spanId");
        };

        filter.doFilterInternal(request, response, chain);

        assertThat(capturedTraceId[0]).isEqualTo("trace-abc");
        assertThat(capturedSpanId[0]).isEqualTo("span-def");
        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("spanId")).isNull();
    }
}
