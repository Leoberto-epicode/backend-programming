package com.pawledger.web;

import com.pawledger.common.auth.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Writes one metadata line for each completed request.
 *
 * <p>The line contains the method, path, status, duration, and user id. Query strings and bodies
 * are omitted because they can carry credentials or clinical text.
 */
@Component
public final class RequestAuditInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestAuditInterceptor.class);
    private static final String STARTED_AT = "pawledger.startedAt";
    private static final String ANONYMOUS = "anonymous";

    private final Clock clock;

    /**
     * Creates the interceptor.
     *
     * @param clock clock used for durations
     */
    public RequestAuditInterceptor(Clock clock) {
        this.clock = clock;
    }

    /**
     * Stores the start time.
     *
     * @param request current request
     * @param response current response
     * @param handler selected handler
     * @return true so the request continues
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(STARTED_AT, clock.millis());
        return true;
    }

    /**
     * Logs request metadata after completion.
     *
     * @param request current request
     * @param response current response
     * @param handler selected handler
     * @param exception handler failure, ignored because the body is not logged
     */
    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception exception
    ) {
        Object started = request.getAttribute(STARTED_AT);
        long duration = 0L;
        if (started instanceof Long start) {
            duration = clock.millis() - start;
        }
        log.info(
                "event=request method={} path={} status={} durationMs={} userId={}",
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                duration,
                currentUserId()
        );
    }

    /**
     * Returns the current user id or an anonymous marker.
     *
     * @return user id text
     */
    public String currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
            return ANONYMOUS;
        }
        return Long.toString(principal.userId());
    }
}
