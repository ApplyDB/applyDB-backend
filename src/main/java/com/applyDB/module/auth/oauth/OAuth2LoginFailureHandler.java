package com.applyDB.module.auth.oauth;

import com.applyDB.config.security.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    private final SecurityProperties properties;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
      //  log.warn("Google sign-in rejected: {}", exception.getMessage());

        log.error("Google OAuth2 authentication failed", exception);

        if (exception instanceof OAuth2AuthenticationException oauthException) {
            log.error("OAuth2 error code: {}",
                    oauthException.getError().getErrorCode());

            log.error("OAuth2 error description: {}",
                    oauthException.getError().getDescription());

            log.error("OAuth2 error URI: {}",
                    oauthException.getError().getUri());
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect(properties.frontendUrl() + "/login?error=oauth_failed");
    }
}