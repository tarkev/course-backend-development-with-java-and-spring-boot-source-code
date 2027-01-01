package com.tarkev.ordermanagement.security.authentication;

public record AuthenticatedUser(String subject) {

    public AuthenticatedUser {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated subject is required.");
        }
    }
}
