package dev.incidentcopilot.order.api;

import dev.incidentcopilot.order.order.Order;
import dev.incidentcopilot.order.order.OrderLine;
import dev.incidentcopilot.order.order.OrderService;
import dev.incidentcopilot.order.order.OrderStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Place and look up orders. */
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Place and look up customer orders")
public class OrderController {

    private static final String TYPE_BASE = "https://incident-copilot.dev/problems/";

    private final OrderService service;

    /** @param service order logic */
    public OrderController(OrderService service) {
        this.service = service;
    }

    /**
     * Places an order. The order is always saved, whatever the outcome, so it can be looked up.
     *
     * @param request customer and lines
     * @return 201 with the order when confirmed; a 402, 409 or 503 problem otherwise
     */
    @PostMapping
    @Operation(summary = "Place an order: reserve stock, then charge payment")
    @ApiResponse(responseCode = "201", description = "Order confirmed: stock reserved and payment authorized")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "402", description = "Order rejected: payment declined")
    @ApiResponse(responseCode = "409", description = "Order rejected: not enough stock or unknown product")
    @ApiResponse(responseCode = "503", description = "Order failed: inventory-svc or payment-svc unavailable")
    public ResponseEntity<?> place(@Valid @RequestBody PlaceOrderRequest request) {
        var lines = request.lines().stream().map(l -> new OrderLine(l.sku(), l.quantity())).toList();
        Order order = service.placeOrder(request.customerId(), lines, request.paymentMethodOrDefault());
        URI location = URI.create("/api/v1/orders/" + order.getId());

        if (order.getStatus() == OrderStatus.CONFIRMED) {
            return ResponseEntity.created(location).body(OrderResponse.from(order));
        }
        return switch (order.getFailureCode()) {
            case OUT_OF_STOCK -> problem(HttpStatus.CONFLICT, "order-rejected", "Order rejected", order, location);
            case PAYMENT_DECLINED -> problem(HttpStatus.PAYMENT_REQUIRED, "payment-declined", "Payment declined",
                    order, location);
            case INVENTORY_UNAVAILABLE -> problem(HttpStatus.SERVICE_UNAVAILABLE, "inventory-unavailable",
                    "Inventory service unavailable", order, location);
            case PAYMENT_UNAVAILABLE -> problem(HttpStatus.SERVICE_UNAVAILABLE, "payment-unavailable",
                    "Payment service unavailable", order, location);
        };
    }

    /**
     * @param id order id
     * @return the order
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get an order")
    public OrderResponse get(@PathVariable UUID id) {
        return OrderResponse.from(service.get(id));
    }

    /**
     * @param customerId customer id
     * @return that customer's orders, newest first
     */
    @GetMapping
    @Operation(summary = "List a customer's orders")
    public List<OrderResponse> forCustomer(@RequestParam String customerId) {
        return service.forCustomer(customerId).stream().map(OrderResponse::from).toList();
    }

    private static ResponseEntity<ProblemDetail> problem(
            HttpStatus status, String type, String title, Order order, URI location) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, order.getFailureReason());
        p.setType(URI.create(TYPE_BASE + type));
        p.setTitle(title);
        p.setProperty("orderId", order.getId());
        p.setProperty("orderStatus", order.getStatus());
        p.setProperty("failureCode", order.getFailureCode());
        return ResponseEntity.status(status).location(location).body(p);
    }
}
