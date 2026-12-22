package com.pawledger.security;

import com.pawledger.common.auth.AuthPrincipal;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import com.pawledger.user.Role;
import com.pawledger.user.User;
import com.pawledger.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests that carry a bearer access token.
 *
 * <p>Roles are loaded from the database on every request so revocation is immediate.
 */
public final class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final SecurityErrorWriter writer;
    private final String headerName;
    private final String prefix;

    /**
     * Creates the filter.
     *
     * @param jwtService token parser
     * @param userRepository user loader
     * @param writer error writer
     * @param properties application properties
     */
    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository,
            SecurityErrorWriter writer,
            AppProperties properties
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.writer = writer;
        this.headerName = properties.security().authorizationHeader();
        this.prefix = properties.security().bearerPrefix();
    }

    /**
     * Authenticates a bearer token or leaves the request anonymous.
     *
     * @param request current request
     * @param response current response
     * @param chain remaining filters
     * @throws ServletException when the chain fails
     * @throws IOException when the chain or the error body fails
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {
        String header = request.getHeader(headerName);
        if (header == null || !header.startsWith(prefix)) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(prefix.length()).trim();
        if (token.isEmpty()) {
            writer.write(response, 401, ErrorCode.TOKEN_INVALID);
            return;
        }
        try {
            authenticate(token);
            chain.doFilter(request, response);
        } catch (ApiException ex) {
            SecurityContextHolder.clearContext();
            writer.write(response, ex.status(), ex.code());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /**
     * Loads the user for a verified token and stores the principal.
     *
     * @param token compact JWT
     */
    public void authenticate(String token) {
        AccessTokenClaims claims = jwtService.parse(token);
        User user = userRepository.findWithRolesById(claims.userId()).orElse(null);
        if (user == null || !user.isEnabled()) {
            throw ApiException.unauthorized(ErrorCode.TOKEN_INVALID);
        }
        Set<String> roles = new HashSet<>();
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        for (Role role : user.getRoles()) {
            String name = role.getName().name();
            roles.add(name);
            authorities.add(new SimpleGrantedAuthority(name));
        }
        AuthPrincipal principal = new AuthPrincipal(user.getId(), Set.copyOf(roles));
        Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * Exposes the filter class placed before the username filter.
     *
     * @return username filter class
     */
    public Class<UsernamePasswordAuthenticationFilter> before() {
        return UsernamePasswordAuthenticationFilter.class;
    }
}
