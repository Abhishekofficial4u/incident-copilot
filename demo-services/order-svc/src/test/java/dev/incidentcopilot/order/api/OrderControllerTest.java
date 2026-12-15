package dev.incidentcopilot.order.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.incidentcopilot.order.order.Order;
import dev.incidentcopilot.order.order.OrderLine;
import dev.incidentcopilot.order.order.OrderNotFoundException;
import dev.incidentcopilot.order.order.OrderService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    static final String BODY = "{\"customerId\":\"c-1\",\"lines\":[{\"sku\":\"SKU-MOUSE\",\"quantity\":1}]}";

    @Autowired MockMvc mvc;
    @MockitoBean OrderService service;

    @Test
    void confirmedOrderReturns201() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)));
        order.confirm(UUID.randomUUID());
        when(service.placeOrder(eq("c-1"), any())).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void rejectedOrderReturns409() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)));
        order.reject("Not enough stock");
        when(service.placeOrder(eq("c-1"), any())).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.orderStatus").value("REJECTED"))
                .andExpect(jsonPath("$.detail").value("Not enough stock"));
    }

    @Test
    void failedOrderReturns503() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)));
        order.fail("timeout");
        when(service.placeOrder(eq("c-1"), any())).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.orderId").value(order.getId().toString()));
    }

    @Test
    void unknownOrderReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(id)).thenThrow(new OrderNotFoundException(id));

        mvc.perform(get("/api/v1/orders/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidRequestReturns400() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{\"lines\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
