package com.tarkev.ordermanagement.shared.api.error;

public record FieldProblem(String field, String code, String message) {
}
