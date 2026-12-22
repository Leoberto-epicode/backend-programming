package com.pawledger.web;

import com.pawledger.config.AppProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registers request id and audit hooks.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties properties;
    private final RequestAuditInterceptor requestAuditInterceptor;

    /**
     * Creates the configuration.
     *
     * @param properties application properties
     * @param requestAuditInterceptor audit interceptor
     */
    public WebConfig(AppProperties properties, RequestAuditInterceptor requestAuditInterceptor) {
        this.properties = properties;
        this.requestAuditInterceptor = requestAuditInterceptor;
    }

    /**
     * Registers the audit interceptor.
     *
     * @param registry interceptor registry
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(requestAuditInterceptor);
    }

    /**
     * Registers the request id filter ahead of security.
     *
     * @return filter registration
     */
    @Bean
    public FilterRegistrationBean<RequestIdFilter> requestIdFilter() {
        FilterRegistrationBean<RequestIdFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new RequestIdFilter(properties.http().requestIdHeader()));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * Returns the response helper.
     *
     * @return response helper
     */
    @Bean
    public Responses responses() {
        return new Responses();
    }
}
