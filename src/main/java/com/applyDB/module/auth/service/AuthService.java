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

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    public RegisterResponse register(RegisterRequest request) {
        UserResponse user = userService.createUser(new CreateUserRequest(
                request.name(),
                request.email(),
                passwordEncoder.encode(request.password())));

        return new RegisterResponse(user.id(), user.name(), user.email());
    }

    public AuthTokens login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.email().strip(), request.password()));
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
}