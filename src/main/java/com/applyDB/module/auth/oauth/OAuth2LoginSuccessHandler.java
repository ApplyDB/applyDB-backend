package com.applyDB.module.auth.oauth;

import com.applyDB.config.security.SecurityProperties;
import com.applyDB.module.auth.controller.RefreshCookie;
import com.applyDB.module.auth.dto.OAuthProfile;
import com.applyDB.module.auth.exception.OAuthLoginException;
import com.applyDB.module.auth.service.OAuthLoginService;
import com.applyDB.module.refreshtoken.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final OAuthLoginService oAuthLoginService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookie refreshCookie;
    private final SecurityProperties properties;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        String path;
        try {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            OAuth2User principal = token.getPrincipal();
            String subject = principal.getAttribute("sub");
            String email = principal.getAttribute("email");
            String name = principal.getAttribute("name");

            UUID userId = oAuthLoginService.login(new OAuthProfile(
                    token.getAuthorizedClientRegistrationId(),
                    subject,
                    email,
                    Boolean.TRUE.equals(principal.getAttribute("email_verified")),
                    name));

            response.addHeader(HttpHeaders.SET_COOKIE,
                    refreshCookie.create(refreshTokenService.issue(userId)));
            path = "/oauth/success";
        } catch (OAuthLoginException ex) {
            path = "/login?error=" + ex.getError().name().toLowerCase(Locale.ROOT);
        } catch (RuntimeException ex) {
            log.error("Google sign-in failed", ex);
            path = "/login?error=oauth_failed";
        }

        // the session only existed to carry the OAuth state
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        response.sendRedirect(properties.frontendUrl() + path);
    }
}