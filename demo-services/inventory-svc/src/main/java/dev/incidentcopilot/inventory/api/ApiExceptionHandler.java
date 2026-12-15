package dev.incidentcopilot.inventory.api;

import dev.incidentcopilot.inventory.item.InsufficientStockException;
import dev.incidentcopilot.inventory.item.ItemNotFoundException;
import dev.incidentcopilot.inventory.reservation.ReservationNotFoundException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns domain exceptions into RFC 9457 problem responses ({@code application/problem+json}).
 * Validation errors (400) are handled by the Spring base class.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String TYPE_BASE = "https://incident-copilot.dev/problems/";

    /**
     * @param e the shortage
     * @return 409 with the SKU and quantities, so callers can show a useful message
     */
    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail insufficientStock(InsufficientStockException e) {
        log.warn("Reservation rejected: {}", e.getMessage());
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        p.setType(URI.create(TYPE_BASE + "insufficient-stock"));
        p.setTitle("Insufficient stock");
        p.setProperty("sku", e.getSku());
        p.setProperty("requested", e.getRequested());
        p.setProperty("available", e.getAvailable());
        return p;
    }

    /**
     * @param e missing item or reservation
     * @return 404
     */
    @ExceptionHandler({ItemNotFoundException.class, ReservationNotFoundException.class})
    public ProblemDetail notFound(RuntimeException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        p.setType(URI.create(TYPE_BASE + "not-found"));
        p.setTitle("Not found");
        return p;
    }
}
