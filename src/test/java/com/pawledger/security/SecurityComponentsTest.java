package com.pawledger.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pawledger.common.auth.AuthPrincipal;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.support.TestProperties;
import com.pawledger.user.Role;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class SecurityComponentsTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final JwtService jwtService = new JwtService(TestProperties.valid(), clock);

    @Test
    void issuesAndRejectsAccessTokens() {
        String token = jwtService.issueAccessToken(4L, Set.of(RoleName.PET_OWNER, RoleName.ADMIN));
        AccessTokenClaims claims = jwtService.parse(token);
        assertEquals(4L, claims.userId());
        assertEquals(1800L, jwtService.accessTokenSeconds());
        assertThrows(ApiException.class, () -> jwtService.parse(token + "x"));
        JwtService expired = new JwtService(TestProperties.valid(), Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC));
        String old = expired.issueAccessToken(4L, Set.of(RoleName.ADMIN));
        ApiException error = assertThrows(ApiException.class, () -> jwtService.parse(old));
        assertEquals(ErrorCode.TOKEN_EXPIRED, error.code());
    }

    @Test
    void hashesAndGeneratesTokens() {
        TokenHasher hasher = new TokenHasher("SHA-256");
        assertEquals(64, hasher.hash("refresh-token").length());
        assertNotEquals(hasher.hash("a"), hasher.hash("b"));
        TokenGenerator generator = new TokenGenerator(new java.security.SecureRandom(), 32);
        assertFalse(generator.generate().isBlank());
        assertThrows(IllegalStateException.class, () -> new TokenHasher("NO-SUCH-DIGEST").hash("x"));
    }

    @Test
    void writesSecurityErrorsAndReadsTheCurrentUser() throws Exception {
        ResourceBundleMessageSource messages = messages();
        SecurityErrorWriter writer = new SecurityErrorWriter(new ObjectMapper().findAndRegisterModules(), messages, clock, TestProperties.valid());
        MockHttpServletResponse response = new MockHttpServletResponse();
        writer.write(response, 401, ErrorCode.UNAUTHENTICATED);
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("UNAUTHENTICATED"));
        MockHttpServletResponse ignored = new MockHttpServletResponse();
        ignored.setCommitted(true);
        writer.write(ignored, 403, ErrorCode.ACCESS_DENIED);
        assertEquals(200, ignored.getStatus());
        RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(writer);
        MockHttpServletResponse unauthenticated = new MockHttpServletResponse();
        entryPoint.commence(new MockHttpServletRequest(), unauthenticated, new BadCredentialsException("hidden"));
        assertEquals(401, unauthenticated.getStatus());
        RestAccessDeniedHandler denied = new RestAccessDeniedHandler(writer);
        MockHttpServletResponse forbidden = new MockHttpServletResponse();
        denied.handle(new MockHttpServletRequest(), forbidden, new org.springframework.security.access.AccessDeniedException("hidden"));
        assertEquals(403, forbidden.getStatus());
        SecurityCurrentUserAccessor accessor = new SecurityCurrentUserAccessor();
        assertThrows(ApiException.class, accessor::requireUserId);
        SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        new AuthPrincipal(9L, Set.of("ADMIN")),
                        null
                )
        );
        assertEquals(9L, accessor.requireUserId());
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesADatabaseUserAndIgnoresADisabledOne() throws Exception {
        User user = new User("ada@example.com", "hash", "Ada", "Lovelace", "+351910000000", clock.instant());
        setId(user, 3L);
        user.replaceRoles(Set.of(new Role(RoleName.PET_OWNER)));
        UserRepository repository = org.mockito.Mockito.mock(UserRepository.class);
        org.mockito.Mockito.when(repository.findWithRolesById(3L)).thenReturn(Optional.of(user));
        SecurityErrorWriter writer = new SecurityErrorWriter(new ObjectMapper().findAndRegisterModules(), messages(), clock, TestProperties.valid());
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, repository, writer, TestProperties.valid());
        assertEquals(org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class, filter.before());
        filter.authenticate(jwtService.issueAccessToken(3L, Set.of(RoleName.PET_OWNER)));
        assertEquals(3L, ((AuthPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).userId());
        SecurityContextHolder.clearContext();
        user.setEnabled(false);
        assertThrows(ApiException.class, () -> filter.authenticate(jwtService.issueAccessToken(3L, Set.of(RoleName.PET_OWNER))));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
        });
        assertEquals(401, response.getStatus());
        MockHttpServletRequest open = new MockHttpServletRequest();
        MockHttpServletResponse passed = new MockHttpServletResponse();
        filter.doFilter(open, passed, (servletRequest, servletResponse) -> ((HttpServletResponse) servletResponse).setStatus(204));
        assertEquals(204, passed.getStatus());
    }

    @Test
    void dummyHashDiffersFromARealPassword() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        DummyPasswordHash dummy = new DummyPasswordHash(encoder);
        assertTrue(encoder.matches(dummy.value(), dummy.value()) || !encoder.matches("ValidPassword1", dummy.value()));
        assertFalse(encoder.matches("ValidPassword1", dummy.value()));
    }

    private ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        return source;
    }

    private void setId(User user, Long id) throws Exception {
        java.lang.reflect.Field field = User.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(user, id);
    }
}
