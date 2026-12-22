package com.pawledger.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Assigns a request id for log correlation and echoes it in a response header.
 */
public final class RequestIdFilter extends OncePerRequestFilter {

    /** MDC key that the log pattern prints. */
    public static final String MDC_KEY = "requestId";

    private final String headerName;

    /**
     * Creates the filter.
     *
     * @param headerName response header that receives the id
     */
    public RequestIdFilter(String headerName) {
        this.headerName = headerName;
    }

    /**
     * Adds the request id around the filter chain.
     *
     * @param request current request
     * @param response current response
     * @param chain remaining filters
     * @throws ServletException when the chain fails
     * @throws IOException when the chain fails
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        MDC.put(MDC_KEY, requestId);
        response.setHeader(headerName, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
