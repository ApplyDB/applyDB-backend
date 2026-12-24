package com.applyDB.module.auth.controller;

import com.applyDB.config.security.SecurityProperties;
import com.applyDB.module.auth.dto.AccessTokenResponse;
import com.applyDB.module.auth.dto.AuthTokens;
import com.applyDB.module.auth.dto.LoginRequest;
import com.applyDB.module.auth.dto.RegisterRequest;
import com.applyDB.module.auth.dto.RegisterResponse;
import com.applyDB.module.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.applyDB.infrastructure.security.AuthPrincipal;
import com.applyDB.module.auth.dto.ChangeEmailRequest;
import com.applyDB.module.auth.dto.ChangePasswordRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import com.applyDB.infrastructure.ratelimit.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RefreshCookie refreshCookie;
    private final SecurityProperties properties;
    private final ClientIpResolver clientIpResolver;

//    @PostMapping("/register")
//    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
//        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
//    }

    @PostMapping("/login")
    public ResponseEntity<AccessTokenResponse> login(@Valid @RequestBody LoginRequest request,
                                                     HttpServletRequest servletRequest) {
        return tokenResponse(authService.login(request, clientIpResolver.resolve(servletRequest)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AccessTokenResponse> refresh(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        return tokenResponse(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.clear())
                .build();
    }

    @PutMapping("/email")
    public ResponseEntity<Void> changeEmail(@AuthenticationPrincipal AuthPrincipal principal,
                                            @Valid @RequestBody ChangeEmailRequest request) {
        authService.changeEmail(principal.id(), request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthPrincipal principal,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        String refreshToken = authService.changePassword(principal.id(), request);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.create(refreshToken))
                .build();
    }

    private ResponseEntity<AccessTokenResponse> tokenResponse(AuthTokens tokens) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.create(tokens.refreshToken()))
                .body(new AccessTokenResponse(
                        tokens.accessToken(), "Bearer",
                        properties.accessTokenTtl().toSeconds()));
    }
}