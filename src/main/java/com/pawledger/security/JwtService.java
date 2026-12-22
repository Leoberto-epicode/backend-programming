package com.pawledger.security;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import com.pawledger.user.RoleName;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;

/**
 * Issues and verifies HMAC access tokens.
 *
 * <p>Authorization does not trust the role claim. The filter reloads roles from the database so a
 * disabled user or a changed role takes effect before the token expires.
 */
public final class JwtService {

    private final AppProperties.Jwt jwt;
    private final SecretKey key;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param properties application properties
     * @param clock clock used for issued-at and expiration
     */
    public JwtService(AppProperties properties, Clock clock) {
        this.jwt = properties.jwt();
        this.clock = clock;
        this.key = Keys.hmacShaKeyFor(jwt.secret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Issues an access token for a user.
     *
     * @param userId user identifier
     * @param roles current roles, stored only as a hint
     * @return compact JWT
     */
    public String issueAccessToken(long userId, Set<RoleName> roles) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(Duration.ofMinutes(jwt.accessTokenMinutes()));
        List<String> roleNames = roles.stream().map(RoleName::name).sorted().toList();
        return Jwts.builder()
                .issuer(jwt.issuer())
                .subject(Long.toString(userId))
                .claim(jwt.rolesClaim(), roleNames)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    /**
     * Verifies an access token.
     *
     * @param token compact JWT
     * @return verified claims
     */
    public AccessTokenClaims parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(jwt.issuer())
                    .clockSkewSeconds(jwt.clockSkewSeconds())
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            long userId = Long.parseLong(claims.getSubject());
            return new AccessTokenClaims(userId, claims.getExpiration().toInstant());
        } catch (ExpiredJwtException ex) {
            throw ApiException.unauthorized(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw ApiException.unauthorized(ErrorCode.TOKEN_INVALID);
        }
    }

    /**
     * Returns the configured access-token lifetime in seconds.
     *
     * @return lifetime in seconds
     */
    public long accessTokenSeconds() {
        return Duration.ofMinutes(jwt.accessTokenMinutes()).toSeconds();
    }
}
