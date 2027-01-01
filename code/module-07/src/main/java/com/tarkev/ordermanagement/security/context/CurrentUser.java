package com.tarkev.ordermanagement.security.context;

import com.tarkev.ordermanagement.order.domain.CustomerId;

public interface CurrentUser {

    CustomerId customerId();
}
