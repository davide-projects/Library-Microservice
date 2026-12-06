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

class RequestLoggingFilterTest {

    private RequestLoggingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RequestLoggingFilter();
        MDC.clear();
    }

    @Test
    void popolaMDC_conCampiRichiesta() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);

        final String[] capturedMethod = new String[1];
        final String[] capturedPath = new String[1];
        FilterChain chain = (ServletRequest req, ServletResponse resp) -> {
            capturedMethod[0] = MDC.get("method");
            capturedPath[0] = MDC.get("path");
        };

        filter.doFilterInternal(request, response, chain);

        assertThat(capturedMethod[0]).isEqualTo("GET");
        assertThat(capturedPath[0]).isEqualTo("/auth/login");
        assertThat(MDC.get("method")).isNull();
        assertThat(MDC.get("path")).isNull();
    }
}
