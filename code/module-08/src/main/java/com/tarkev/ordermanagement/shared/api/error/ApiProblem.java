package com.tarkev.ordermanagement.shared.api.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.net.URI;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiProblem(URI type, String title, int status, String detail,
        String instance, String code, List<FieldProblem> errors) {
}
