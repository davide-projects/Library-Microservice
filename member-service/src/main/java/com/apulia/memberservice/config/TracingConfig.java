package com.apulia.memberservice.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registra il filtro di tracing (lettura header B3 in ingresso + popolamento MDC)
 * su tutte le URL del member-service (Fase D2).
 */
@Configuration
public class TracingConfig {

    @Bean
    public TracingFilter tracingFilter() {
        return new TracingFilter();
    }

    @Bean
    public FilterRegistrationBean<TracingFilter> tracingFilterRegistration(TracingFilter filter) {
        FilterRegistrationBean<TracingFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(filter);
        registration.addUrlPatterns("/*");
        registration.setOrder(1);
        return registration;
    }
}
