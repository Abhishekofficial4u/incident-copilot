package dev.incidentcopilot.payment.api;

import dev.incidentcopilot.payment.payment.Payment;
import dev.incidentcopilot.payment.payment.PaymentService;
import dev.incidentcopilot.payment.payment.PaymentStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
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

/** Authorize payments for orders. Called by order-svc. */
@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Authorize payments for orders")
public class PaymentController {

    private final PaymentService service;

    /** @param service payment logic */
    public PaymentController(PaymentService service) {
        this.service = service;
    }

    /**
     * @param request order, amount and payment token
     * @return 201 when authorized; 402 problem when declined (the decline is still recorded)
     */
    @PostMapping
    @Operation(summary = "Authorize a payment for an order (idempotent per order id)")
    @ApiResponse(responseCode = "201", description = "Payment authorized")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "402", description = "Payment declined by the card gateway")
    public ResponseEntity<?> authorize(@Valid @RequestBody AuthorizePaymentRequest request) {
        Payment payment = service.authorize(request.toRequest());
        URI location = URI.create("/api/v1/payments/" + payment.getId());
        if (payment.getStatus() == PaymentStatus.AUTHORIZED) {
            return ResponseEntity.created(location).body(PaymentResponse.from(payment));
        }
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED,
                "Payment declined: " + payment.getDeclineReason());
        p.setType(URI.create("https://incident-copilot.dev/problems/payment-declined"));
        p.setTitle("Payment declined");
        p.setProperty("paymentId", payment.getId());
        p.setProperty("declineReason", payment.getDeclineReason());
        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).location(location).body(p);
    }

    /**
     * @param id payment id
     * @return the payment
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get a payment")
    public PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(service.get(id));
    }

    /**
     * @param orderId order id
     * @return the payment for that order
     */
    @GetMapping
    @Operation(summary = "Get the payment for an order")
    public PaymentResponse forOrder(@RequestParam String orderId) {
        return PaymentResponse.from(service.forOrder(orderId));
    }
}
