package com.tarkev.ordermanagement.security.context;

import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.security.authentication.AuthenticatedUser;

public interface CurrentUser {

    AuthenticatedUser get();

    default CustomerId customerId() {
        return new CustomerId(get().subject());
    }
}
