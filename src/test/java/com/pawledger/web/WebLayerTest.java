package com.pawledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pawledger.common.auth.AuthPrincipal;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.config.ApiPaths;
import com.pawledger.support.TestProperties;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class WebLayerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void buildsCreatedResponsesAndRequestIds() throws Exception {
        var created = new Responses().created(ApiPaths.USERS, 4L, "body");
        assertEquals(URI.create("/api/v1/users/4"), created.getHeaders().getLocation());
        assertEquals("body", created.getBody());
        MockHttpServletResponse response = new MockHttpServletResponse();
        new RequestIdFilter("X-Request-Id").doFilter(new MockHttpServletRequest(), response, (request, servletResponse) -> {
            assertTrue(MDC.get(RequestIdFilter.MDC_KEY).length() > 10);
        });
        assertFalse(response.getHeader("X-Request-Id").isBlank());
        assertEquals(null, MDC.get(RequestIdFilter.MDC_KEY));
    }

    @Test
    void auditsTheUserIdWithoutTheQueryString() throws Exception {
        RequestAuditInterceptor interceptor = new RequestAuditInterceptor(clock);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/4");
        request.setQueryString("email=secret@example.com");
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request, response, this));
        assertEquals("anonymous", interceptor.currentUserId());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new AuthPrincipal(4L, Set.of("ADMIN")), null)
        );
        assertEquals("4", interceptor.currentUserId());
        interceptor.afterCompletion(request, response, this, null);
    }

    @Test
    void mapsErrorsWithoutEchoingTheExceptionMessage() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        GlobalExceptionHandler handler = new GlobalExceptionHandler(clock, messages, TestProperties.valid());
        var api = handler.handleApi(ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("email", ErrorCode.INVALID_EMAIL))));
        assertEquals(400, api.getStatusCode().value());
        assertEquals("INVALID_EMAIL", api.getBody().fields().get(0).code());
        var malformed = handler.handleUnreadable(new org.springframework.http.converter.HttpMessageNotReadableException("password=secret"));
        assertFalse(malformed.getBody().message().contains("secret"));
        var missing = handler.handleMissing(new MissingServletRequestParameterException("from", "Instant"));
        assertEquals("from", missing.getBody().fields().get(0).field());
        var mismatch = handler.handleTypeMismatch(new MethodArgumentTypeMismatchException("abc", Long.class, "id", null, new IllegalArgumentException("abc")));
        assertEquals("id", mismatch.getBody().fields().get(0).field());
        assertEquals(400, handler.handleUpload(new org.springframework.web.multipart.MaxUploadSizeExceededException(1)).getStatusCode().value());
        assertEquals(409, handler.handleIntegrity(new org.springframework.dao.DataIntegrityViolationException("email=ada@example.com")).getStatusCode().value());
        assertEquals(409, handler.handleConcurrency(new org.springframework.dao.CannotAcquireLockException("locked")).getStatusCode().value());
        assertEquals(403, handler.handleDenied(new org.springframework.security.access.AccessDeniedException("no")).getStatusCode().value());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/missing");
        assertEquals(404, handler.handleNoHandler(new org.springframework.web.servlet.NoHandlerFoundException("GET", "/missing", new org.springframework.http.HttpHeaders()), request).getStatusCode().value());
        assertEquals(404, handler.handleNoResource(new org.springframework.web.servlet.resource.NoResourceFoundException(org.springframework.http.HttpMethod.GET, "/missing"), request).getStatusCode().value());
        assertEquals(405, handler.handleMethod(new HttpRequestMethodNotSupportedException("TRACE")).getStatusCode().value());
        assertEquals(415, handler.handleMedia(new org.springframework.web.HttpMediaTypeNotSupportedException("text/plain")).getStatusCode().value());
        var unexpected = handler.handleUnexpected(new IllegalStateException("password=secret"));
        assertEquals("INTERNAL_ERROR", unexpected.getBody().code());
        assertFalse(unexpected.getBody().message().contains("secret"));
        assertTrue(handler.frames(new IllegalStateException("password=secret")).contains(WebLayerTest.class.getName()));
        assertFalse(handler.frames(new IllegalStateException("password=secret")).contains("password=secret"));
    }
}
