package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.reservation.ReservationLine;
import dev.incidentcopilot.inventory.reservation.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Reserve and release stock for orders. Called by order-svc. */
@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Reservations", description = "Hold and release stock for orders")
public class ReservationController {

    private final ReservationService service;

    /** @param service reservation logic */
    public ReservationController(ReservationService service) {
        this.service = service;
    }

    /**
     * @param request order id and lines to reserve
     * @return 201 with the reservation (also returned, unchanged, when retried with the same order id)
     */
    @PostMapping
    @Operation(summary = "Reserve stock for an order (idempotent per order id)")
    @ApiResponse(responseCode = "201", description = "Stock reserved")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Unknown SKU")
    @ApiResponse(responseCode = "409", description = "Not enough stock; nothing was reserved")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReserveRequest request) {
        var lines = request.lines().stream()
                .map(l -> new ReservationLine(l.sku(), l.quantity()))
                .toList();
        var reservation = ReservationResponse.from(service.reserve(request.orderId(), lines));
        return ResponseEntity.created(URI.create("/api/v1/reservations/" + reservation.id())).body(reservation);
    }

    /**
     * @param id reservation id
     * @return the reservation
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get a reservation")
    public ReservationResponse get(@PathVariable UUID id) {
        return ReservationResponse.from(service.get(id));
    }

    /**
     * @param id reservation id
     * @return the released reservation
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Release a reservation and return its stock (idempotent)")
    public ReservationResponse release(@PathVariable UUID id) {
        return ReservationResponse.from(service.release(id));
    }
}
