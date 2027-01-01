package com.tarkev.ordermanagement.security.context;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@Profile("local")
class LocalCurrentUser implements CurrentUser {

    private final HttpServletRequest request;

    LocalCurrentUser(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public CustomerId customerId() {
        String value = request.getHeader("X-Customer-Id");
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "X-Customer-Id header is required locally");
        }
        return new CustomerId(value);
    }
}
