package com.tarkev.ordermanagement.product.persistence;

import java.util.UUID;

interface ProductBrowseRow {

    UUID getId();

    String getName();

    long getPriceCents();
}
