package com.tarkev.ordermanagement.product.application;

public record CreateProductCommand(String name, long priceCents) {
}
