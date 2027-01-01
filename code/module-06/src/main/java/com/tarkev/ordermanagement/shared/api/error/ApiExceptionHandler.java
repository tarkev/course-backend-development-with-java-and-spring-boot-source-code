package com.tarkev.ordermanagement.shared.api.error;

import com.tarkev.ordermanagement.order.application.OrderNotFound;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(OrderNotFound.class)
    ResponseEntity<Object> orderNotFound(HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "order-not-found",
                "Order not found", "The requested order could not be found.",
                "ORDER_NOT_FOUND", request.getRequestURI(), null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> unexpected(Exception exception,
            HttpServletRequest request) {
        log.error("Unexpected failure on {}", request.getRequestURI(),
                exception);
        return internalError(request.getRequestURI());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = exception.getFieldErrors().stream()
                .map(error -> new FieldProblem(error.getField(),
                        fieldCode(error), error.getDefaultMessage()))
                .toList();
        return validationProblem(errors, path(request));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request failed on {}", path(request), exception);
            return internalError(path(request));
        }
        return ResponseEntity.status(status).headers(headers)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(new ApiProblem(problemType("invalid-request"),
                        "Invalid request", status.value(),
                        "The request could not be processed.",
                        path(request), "INVALID_REQUEST", null));
    }

    ResponseEntity<Object> validationProblem(List<FieldProblem> errors,
            String instance) {
        return problem(HttpStatus.BAD_REQUEST, "validation-error",
                "Validation failed", "One or more fields are invalid.",
                "VALIDATION_ERROR", instance, errors);
    }

    static String fieldCode(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        String constraint = codes == null ? "" : codes[codes.length - 1];
        return switch (constraint) {
            case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
            default -> "INVALID_VALUE";
        };
    }

    static String path(WebRequest request) {
        return ((ServletWebRequest) request).getRequest().getRequestURI();
    }

    private ResponseEntity<Object> internalError(String instance) {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error",
                "Internal server error",
                "An unexpected error occurred while processing the request.",
                "INTERNAL_ERROR", instance, null);
    }

    private static ResponseEntity<Object> problem(HttpStatus status,
            String type, String title, String detail, String code,
            String instance, List<FieldProblem> errors) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(new ApiProblem(problemType(type), title, status.value(),
                        detail, instance, code, errors));
    }

    private static URI problemType(String type) {
        return URI.create("https://api.tarkev.com/problems/" + type);
    }
}
