package com.applyDB.infrastructure.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class ClientIpResolver {

    // Revisit when deploying behind Netlify and Render
    public String resolve(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}