package com.tarkev.ordermanagement.shared.api.error;

import com.tarkev.ordermanagement.inventory.application.InventoryNotFound;
import com.tarkev.ordermanagement.inventory.domain.InsufficientInventory;
import com.tarkev.ordermanagement.order.application.DuplicateProductLine;
import com.tarkev.ordermanagement.order.application.IdempotencyKeyReused;
import com.tarkev.ordermanagement.order.application.OrderNotFound;
import com.tarkev.ordermanagement.order.application.PaymentDeclined;
import com.tarkev.ordermanagement.order.application.PaymentInProgress;
import com.tarkev.ordermanagement.order.application.ProductNotOrderable;
import com.tarkev.ordermanagement.order.application.RefundInProgress;
import com.tarkev.ordermanagement.order.application.RefundRejected;
import com.tarkev.ordermanagement.order.domain.OrderNotCancellable;
import com.tarkev.ordermanagement.order.domain.OrderNotPayable;
import com.tarkev.ordermanagement.order.domain.OrderNotRefundable;
import com.tarkev.ordermanagement.payment.application.PaymentOutcomeUnknown;
import com.tarkev.ordermanagement.payment.application.PaymentProviderUnavailable;
import com.tarkev.ordermanagement.product.application.ProductNotFound;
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
import org.springframework.web.method.annotation.HandlerMethodValidationException;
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

    @ExceptionHandler(ProductNotFound.class)
    ResponseEntity<Object> productNotFound(HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "product-not-found",
                "Product not found", "The requested product was not found.",
                "PRODUCT_NOT_FOUND", request.getRequestURI(), null);
    }

    @ExceptionHandler(InventoryNotFound.class)
    ResponseEntity<Object> inventoryNotFound(HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "inventory-not-found",
                "Inventory not found",
                "No inventory exists for the requested product.",
                "INVENTORY_NOT_FOUND", request.getRequestURI(), null);
    }

    @ExceptionHandler(DuplicateProductLine.class)
    ResponseEntity<Object> duplicateProductLine(HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "invalid-request",
                "Invalid request", "Each product may appear only once.",
                "INVALID_REQUEST", request.getRequestURI(), null);
    }

    @ExceptionHandler(ProductNotOrderable.class)
    ResponseEntity<Object> productNotOrderable(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "product-not-orderable",
                "Product not orderable",
                "A requested product cannot be ordered.",
                "PRODUCT_NOT_ORDERABLE", request.getRequestURI(), null);
    }

    @ExceptionHandler(InsufficientInventory.class)
    ResponseEntity<Object> insufficientInventory(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "insufficient-inventory",
                "Insufficient inventory",
                "Not enough inventory is available for the requested quantity.",
                "INSUFFICIENT_INVENTORY", request.getRequestURI(), null);
    }

    @ExceptionHandler(OrderNotCancellable.class)
    ResponseEntity<Object> orderNotCancellable(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "order-not-cancellable",
                "Order not cancellable",
                "Only unpaid orders can be cancelled.",
                "ORDER_NOT_CANCELLABLE", request.getRequestURI(), null);
    }

    @ExceptionHandler(OrderNotPayable.class)
    ResponseEntity<Object> orderNotPayable(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "order-not-payable",
                "Order not payable", "Only unpaid orders can be paid.",
                "ORDER_NOT_PAYABLE", request.getRequestURI(), null);
    }

    @ExceptionHandler(PaymentInProgress.class)
    ResponseEntity<Object> paymentInProgress(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "payment-in-progress",
                "Payment in progress",
                "A payment for this order is already being processed.",
                "PAYMENT_IN_PROGRESS", request.getRequestURI(), null);
    }

    @ExceptionHandler(PaymentDeclined.class)
    ResponseEntity<Object> paymentDeclined(HttpServletRequest request) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "payment-declined",
                "Payment declined", "The payment was declined.",
                "PAYMENT_DECLINED", request.getRequestURI(), null);
    }

    @ExceptionHandler({PaymentOutcomeUnknown.class,
            PaymentProviderUnavailable.class})
    ResponseEntity<Object> paymentProviderUnavailable(
            RuntimeException exception, HttpServletRequest request) {
        log.warn("Payment provider failure on {}", request.getRequestURI(),
                exception);
        return problem(HttpStatus.SERVICE_UNAVAILABLE,
                "payment-provider-unavailable", "Payment provider unavailable",
                "The payment provider could not confirm the outcome. "
                        + "Check the order before trying again.",
                "PAYMENT_PROVIDER_UNAVAILABLE", request.getRequestURI(), null);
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
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = exception.getParameterValidationResults()
                .stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldProblem(
                                result.getMethodParameter().getParameterName(),
                                fieldCode(error), error.getDefaultMessage())))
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

    @ExceptionHandler(IdempotencyKeyReused.class)
    ResponseEntity<Object> idempotencyKeyReused(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "idempotency-key-reused",
                "Idempotency key reused",
                "The idempotency key was already used for a different order request.",
                "IDEMPOTENCY_KEY_REUSED", request.getRequestURI(), null);
    }

    @ExceptionHandler(OrderNotRefundable.class)
    ResponseEntity<Object> orderNotRefundable(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "order-not-refundable",
                "Order cannot be refunded", "Only paid orders can be refunded.",
                "ORDER_NOT_REFUNDABLE", request.getRequestURI(), null);
    }

    @ExceptionHandler(RefundInProgress.class)
    ResponseEntity<Object> refundInProgress(HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "refund-in-progress",
                "Refund in progress",
                "A refund for this order is already being processed.",
                "REFUND_IN_PROGRESS", request.getRequestURI(), null);
    }

    @ExceptionHandler(RefundRejected.class)
    ResponseEntity<Object> refundRejected(HttpServletRequest request) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "refund-rejected",
                "Refund rejected", "The refund was rejected.",
                "REFUND_REJECTED", request.getRequestURI(), null);
    }
}
