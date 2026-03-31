package com.inloader.config.api.controller;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.security.Principal;

final class SecurityUtils {

    private SecurityUtils() {
    }

    static String extractUsername(Principal principal) {
        if (principal instanceof JwtAuthenticationToken jwtAuth) {
            Object username = jwtAuth.getTokenAttributes().get("preferred_username");
            if (username != null) {
                return username.toString();
            }
        }
        return principal != null ? principal.getName() : "system";
    }
}
