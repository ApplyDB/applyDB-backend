package com.applyDB.module.auth.service;

import com.applyDB.infrastructure.security.JwtService;
import com.applyDB.module.auth.dto.AuthTokens;
import com.applyDB.module.auth.dto.LoginRequest;
import com.applyDB.module.auth.dto.RegisterRequest;
import com.applyDB.module.auth.dto.RegisterResponse;
import com.applyDB.module.refreshtoken.dto.RotatedToken;
import com.applyDB.module.refreshtoken.exception.InvalidRefreshTokenException;
import com.applyDB.module.refreshtoken.service.RefreshTokenService;
import com.applyDB.module.user.dto.CreateUserRequest;
import com.applyDB.module.user.dto.UserResponse;
import com.applyDB.module.user.service.CustomUserDetails;
import com.applyDB.module.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.applyDB.module.auth.dto.ChangeEmailRequest;
import com.applyDB.module.auth.dto.ChangePasswordRequest;
import com.applyDB.module.auth.exception.PasswordCheckException;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import com.applyDB.infrastructure.ratelimit.RateLimitRule;
import com.applyDB.infrastructure.ratelimit.RateLimiter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;

    public RegisterResponse register(RegisterRequest request) {
        UserResponse user = userService.createUser(new CreateUserRequest(
                request.name(),
                request.email(),
                passwordEncoder.encode(request.password())));

        return new RegisterResponse(user.id(), user.name(), user.email());
    }

    public AuthTokens login(LoginRequest request, String clientIp) {
        String email = request.email().strip();
        String attemptKey = email.toLowerCase(Locale.ROOT) + "|" + clientIp;
        // taken before the check, so parallel guesses cannot slip through
        rateLimiter.consume(RateLimitRule.LOGIN_FAILURE, attemptKey);

        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        rateLimiter.refund(RateLimitRule.LOGIN_FAILURE, attemptKey);
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();

        return new AuthTokens(
                jwtService.createAccessToken(user.getId()),
                refreshTokenService.issue(user.getId()));
    }

    // not @Transactional: an outer rollback would undo the reuse revocation
    public AuthTokens refresh(String refreshToken) {
        if (refreshToken == null) throw new InvalidRefreshTokenException();
        RotatedToken rotated = refreshTokenService.rotate(refreshToken);
        if (!userService.isEnabled(rotated.userId())) {
            refreshTokenService.revoke(rotated.refreshToken());
            throw new InvalidRefreshTokenException();
        }
        return new AuthTokens(
                jwtService.createAccessToken(rotated.userId()),
                rotated.refreshToken());
    }

    public void logout(String refreshToken) {
        if (refreshToken == null) return;
        refreshTokenService.revoke(refreshToken);
    }

    public void changeEmail(UUID userId, ChangeEmailRequest request) {
        verifyPassword(userId, request.currentPassword());
        userService.changeEmail(userId, request.email());
    }

    /** Ends every session and returns a new refresh token for this one. */
    @Transactional
    public String changePassword(UUID userId, ChangePasswordRequest request) {
        verifyPassword(userId, request.currentPassword());
        if (request.newPassword().equals(request.currentPassword())) {
            throw new PasswordCheckException("The new password must be different");
        }
        userService.changePassword(userId, passwordEncoder.encode(request.newPassword()));
        refreshTokenService.revokeAll(userId);
        return refreshTokenService.issue(userId);
    }

    private void verifyPassword(UUID userId, String rawPassword) {
        String hash = userService.findPasswordHash(userId)
                .orElseThrow(() -> new PasswordCheckException("This account has no password"));
        rateLimiter.consume(RateLimitRule.PASSWORD_CHECK, userId.toString());
        if (!passwordEncoder.matches(rawPassword, hash)) {
            throw new PasswordCheckException("Current password is incorrect");
        }
        rateLimiter.refund(RateLimitRule.PASSWORD_CHECK, userId.toString());
    }


}