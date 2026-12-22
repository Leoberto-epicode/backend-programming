package com.pawledger.auth;

import com.pawledger.config.ApiPaths;
import com.pawledger.user.UserModels.AuthResponse;
import com.pawledger.user.UserModels.LoginRequest;
import com.pawledger.user.UserModels.LogoutRequest;
import com.pawledger.user.UserModels.RefreshRequest;
import com.pawledger.user.UserModels.RegisterRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public authentication endpoints.
 */
@RestController
public class AuthController {

    private final AuthService authService;

    /**
     * Creates the controller.
     *
     * @param authService authentication service
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Registers a pet owner.
     *
     * @param request registration payload
     * @return session
     */
    @PostMapping(ApiPaths.REGISTER)
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /**
     * Logs a user in.
     *
     * @param request login payload
     * @return session
     */
    @PostMapping(ApiPaths.LOGIN)
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Rotates a refresh token.
     *
     * @param request refresh payload
     * @return session
     */
    @PostMapping(ApiPaths.REFRESH)
    public AuthResponse refresh(@RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    /**
     * Revokes a refresh token.
     *
     * @param request logout payload
     */
    @PostMapping(ApiPaths.LOGOUT)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestBody LogoutRequest request) {
        authService.logout(request);
    }
}
