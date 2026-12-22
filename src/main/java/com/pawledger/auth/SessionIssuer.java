package com.pawledger.auth;

import com.pawledger.config.AppProperties;
import com.pawledger.security.JwtService;
import com.pawledger.security.TokenGenerator;
import com.pawledger.security.TokenHasher;
import com.pawledger.user.RefreshToken;
import com.pawledger.user.RefreshTokenRepository;
import com.pawledger.user.Role;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserModels.AuthResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Issues an access token and a stored refresh token.
 */
@Component
public final class SessionIssuer {

    private final JwtService jwtService;
    private final TokenGenerator tokenGenerator;
    private final TokenHasher tokenHasher;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AppProperties properties;
    private final Clock clock;

    /**
     * Creates the issuer.
     *
     * @param jwtService access token service
     * @param tokenGenerator refresh token generator
     * @param tokenHasher refresh token hasher
     * @param refreshTokenRepository refresh token repository
     * @param properties application properties
     * @param clock clock
     */
    public SessionIssuer(
            JwtService jwtService,
            TokenGenerator tokenGenerator,
            TokenHasher tokenHasher,
            RefreshTokenRepository refreshTokenRepository,
            AppProperties properties,
            Clock clock
    ) {
        this.jwtService = jwtService;
        this.tokenGenerator = tokenGenerator;
        this.tokenHasher = tokenHasher;
        this.refreshTokenRepository = refreshTokenRepository;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Issues a session for a user whose roles are already loaded.
     *
     * @param user account
     * @return tokens and role names
     */
    public AuthResponse issue(User user) {
        String refreshToken = tokenGenerator.generate();
        Instant expiresAt = clock.instant().plus(Duration.ofDays(properties.jwt().refreshTokenDays()));
        refreshTokenRepository.save(new RefreshToken(user, tokenHasher.hash(refreshToken), expiresAt));
        Set<RoleName> roles = new HashSet<>();
        for (Role role : user.getRoles()) {
            roles.add(role.getName());
        }
        String accessToken = jwtService.issueAccessToken(user.getId(), roles);
        List<String> roleNames = new ArrayList<>();
        for (RoleName role : roles) {
            roleNames.add(role.name());
        }
        roleNames.sort(String::compareTo);
        return new AuthResponse(
                properties.security().tokenType(),
                accessToken,
                refreshToken,
                jwtService.accessTokenSeconds(),
                user.getId(),
                List.copyOf(roleNames)
        );
    }
}
