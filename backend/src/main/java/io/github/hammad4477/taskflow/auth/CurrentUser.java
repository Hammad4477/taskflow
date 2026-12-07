package io.github.hammad4477.taskflow.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public record CurrentUser(Long id, String email) {

    public static CurrentUser from(Authentication authentication) {
        JwtAuthenticationToken token = (JwtAuthenticationToken) authentication;
        Number uid = token.getToken().getClaim("uid");
        return new CurrentUser(uid.longValue(), token.getName());
    }
}
