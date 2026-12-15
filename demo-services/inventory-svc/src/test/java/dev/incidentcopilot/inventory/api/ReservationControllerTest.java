package dev.incidentcopilot.inventory.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.incidentcopilot.inventory.item.InsufficientStockException;
import dev.incidentcopilot.inventory.reservation.Reservation;
import dev.incidentcopilot.inventory.reservation.ReservationLine;
import dev.incidentcopilot.inventory.reservation.ReservationService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservationController.class)
class ReservationControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ReservationService service;

    @Test
    void reserveReturns201WithLocation() throws Exception {
        var reservation = new Reservation("o-1", List.of(new ReservationLine("SKU-MOUSE", 2)));
        when(service.reserve(eq("o-1"), any())).thenReturn(reservation);

        mvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"o-1\",\"lines\":[{\"sku\":\"SKU-MOUSE\",\"quantity\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/reservations/" + reservation.getId()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lines[0].sku").value("SKU-MOUSE"));
    }

    @Test
    void invalidRequestReturns400() throws Exception {
        mvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"\",\"lines\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shortStockReturns409Problem() throws Exception {
        when(service.reserve(eq("o-2"), any())).thenThrow(new InsufficientStockException("SKU-WEBCAM", 9, 5));

        mvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"o-2\",\"lines\":[{\"sku\":\"SKU-WEBCAM\",\"quantity\":9}]}"))
                .andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.title").value("Insufficient stock"))
                .andExpect(jsonPath("$.sku").value("SKU-WEBCAM"))
                .andExpect(jsonPath("$.available").value(5));
    }
}
