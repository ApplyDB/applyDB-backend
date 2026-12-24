package com.applyDB.infrastructure.ratelimit;

import com.applyDB.infrastructure.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Map<String, RateLimitRule> ROUTES = Map.of(
            "POST /api/v1/auth/login", RateLimitRule.LOGIN,
            "POST /api/v1/auth/register", RateLimitRule.REGISTER,
            "POST /api/v1/auth/refresh", RateLimitRule.REFRESH,
            "POST /api/v1/files", RateLimitRule.FILE_UPLOAD,
            "PUT /api/v1/users/me/picture", RateLimitRule.PICTURE_UPLOAD);

    private final RateLimiter rateLimiter;
    private final ClientIpResolver clientIpResolver;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        RateLimitRule rule = ROUTES.get(request.getMethod() + " " + pattern);
        if (rule != null) {
            rateLimiter.consume(rule, rule.isPerUser() ? currentUserId() : clientIpResolver.resolve(request));
        }
        return true;
    }

    // per-user routes are protected, so the principal is always present
    private String currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ((AuthPrincipal) authentication.getPrincipal()).id().toString();
    }
}