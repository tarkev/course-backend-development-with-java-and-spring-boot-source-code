package com.tarkev.ordermanagement.security.context;

import com.tarkev.ordermanagement.security.authentication.AuthenticatedUser;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class SpringSecurityCurrentUser implements CurrentUser {

    @Override
    public AuthenticatedUser get() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new IllegalStateException(
                    "No authenticated user: is this endpoint protected?");
        }
        return new AuthenticatedUser(token.getToken().getSubject());
    }
}
