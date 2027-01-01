package com.tarkev.ordermanagement.order.api;

import com.tarkev.ordermanagement.order.application.CancelOrderCommand;
import com.tarkev.ordermanagement.order.application.CancelOrderUseCase;
import com.tarkev.ordermanagement.order.application.CreateOrderCommand;
import com.tarkev.ordermanagement.order.application.CreateOrderResult;
import com.tarkev.ordermanagement.order.application.CreateOrderUseCase;
import com.tarkev.ordermanagement.order.application.GetOrderHistoryUseCase;
import com.tarkev.ordermanagement.order.application.GetOrderUseCase;
import com.tarkev.ordermanagement.order.application.IdempotencyKey;
import com.tarkev.ordermanagement.order.application.OrderSummary;
import com.tarkev.ordermanagement.order.application.PayOrderCommand;
import com.tarkev.ordermanagement.order.application.PayOrderUseCase;
import com.tarkev.ordermanagement.order.application.RefundOrderCommand;
import com.tarkev.ordermanagement.order.application.RefundOrderUseCase;
import com.tarkev.ordermanagement.order.domain.CustomerId;
import com.tarkev.ordermanagement.order.domain.Order;
import com.tarkev.ordermanagement.order.domain.OrderId;
import com.tarkev.ordermanagement.product.domain.ProductId;
import com.tarkev.ordermanagement.security.context.CurrentUser;
import com.tarkev.ordermanagement.shared.api.PageResponse;
import com.tarkev.ordermanagement.shared.api.error.ApiProblem;
import com.tarkev.ordermanagement.shared.application.PageQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderHandler {

    private final CurrentUser currentUser;
    private final CreateOrderUseCase createOrder;
    private final GetOrderHistoryUseCase getOrderHistory;
    private final GetOrderUseCase getOrder;
    private final CancelOrderUseCase cancelOrder;
    private final PayOrderUseCase payOrder;
    private final RefundOrderUseCase refundOrder;

    public OrderHandler(CurrentUser currentUser, CreateOrderUseCase createOrder,
            GetOrderHistoryUseCase getOrderHistory, GetOrderUseCase getOrder,
            CancelOrderUseCase cancelOrder, PayOrderUseCase payOrder,
            RefundOrderUseCase refundOrder) {
        this.currentUser = currentUser;
        this.createOrder = createOrder;
        this.getOrderHistory = getOrderHistory;
        this.getOrder = getOrder;
        this.cancelOrder = cancelOrder;
        this.payOrder = payOrder;
        this.refundOrder = refundOrder;
    }

    @Operation(operationId = "createOrder", summary = "Create an order",
            description = """
                    Creates an unpaid order for the authenticated customer
                    using authoritative server-side Product prices. A retry
                    with the same Idempotency-Key returns the original order.
                    """)
    @ApiResponse(responseCode = "201", description = "Order created")
    @ApiResponse(responseCode = "200", description = "Earlier request replayed")
    @ApiResponse(responseCode = "409", description = "PRODUCT_NOT_ORDERABLE, "
            + "INSUFFICIENT_INVENTORY or IDEMPOTENCY_KEY_REUSED",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        CreateOrderResult result = createOrder.execute(new CreateOrderCommand(
                currentUser.customerId(),
                toIdempotencyKey(idempotencyKey),
                request.items().stream().map(item -> new CreateOrderCommand.Item(
                        toProductId(item.productId()), item.quantity())).toList()));

        Order order = result.order();
        URI location = URI.create("/api/v1/orders/" + order.id().value());
        ResponseEntity.BodyBuilder response =
                result.outcome() == CreateOrderResult.Outcome.CREATED
                        ? ResponseEntity.created(location)
                        : ResponseEntity.ok().location(location);
        return response.body(OrderResponse.from(order));
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> history(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(
                getOrderHistory.execute(currentUser.customerId(),
                        new PageQuery(page, size)),
                OrderHandler::toSummaryResponse);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable String orderId) {
        return OrderResponse.from(
                getOrder.execute(toOrderId(orderId), currentUser.customerId()));
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable String orderId) {
        Order order = cancelOrder.execute(new CancelOrderCommand(
                currentUser.customerId(), toOrderId(orderId)));
        return OrderResponse.from(order);
    }

    private static OrderSummaryResponse toSummaryResponse(OrderSummary summary) {
        return new OrderSummaryResponse(summary.id().value().toString(),
                summary.status().name(), summary.createdAt(),
                summary.totalCents());
    }

    private OrderId toOrderId(String rawOrderId) {
        try {
            return new OrderId(UUID.fromString(rawOrderId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed order ID", exception);
        }
    }

    private ProductId toProductId(String rawProductId) {
        try {
            return new ProductId(UUID.fromString(rawProductId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed product ID", exception);
        }
    }

    @Operation(operationId = "payOrder", summary = "Pay an order",
            description = """
                    Pays an UNPAID order of the authenticated customer.
                    The amount is the order total; there is no request body.
                    """)
    @ApiResponse(responseCode = "200", description = "Order paid")
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "409",
            description = "ORDER_NOT_PAYABLE or PAYMENT_IN_PROGRESS",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "422", description = "PAYMENT_DECLINED",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "503",
            description = "PAYMENT_PROVIDER_UNAVAILABLE: payment not confirmed",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @PostMapping("/{orderId}/pay")
    public OrderResponse pay(
            @Parameter(schema = @Schema(format = "uuid"))
            @PathVariable String orderId) {
        Order order = payOrder.execute(new PayOrderCommand(
                currentUser.customerId(), toOrderId(orderId)));
        return OrderResponse.from(order);
    }

    private IdempotencyKey toIdempotencyKey(String raw) {
        try {
            return new IdempotencyKey(UUID.fromString(raw));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Malformed Idempotency-Key", exception);
        }
    }

    @Operation(operationId = "refundOrder", summary = "Refund an order",
            description = """
                    Refunds the full amount of a PAID order. Administrators only;
                    there is no request body.
                    """)
    @ApiResponse(responseCode = "200", description = "Order refunded")
    @ApiResponse(responseCode = "404", description = "ORDER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "409",
            description = "ORDER_NOT_REFUNDABLE or REFUND_IN_PROGRESS",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "422", description = "REFUND_REJECTED",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "503",
            description = "PAYMENT_PROVIDER_UNAVAILABLE: outcome not confirmed",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblem.class)))
    @PostMapping("/{orderId}/refund")
    public OrderResponse refund(
            @Parameter(schema = @Schema(format = "uuid"))
            @PathVariable String orderId) {
        Order order = refundOrder.execute(
                new RefundOrderCommand(toOrderId(orderId)));
        return OrderResponse.from(order);
    }
}
