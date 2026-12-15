package dev.incidentcopilot.order.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.incidentcopilot.order.order.FailureCode;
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
        when(service.placeOrder(eq("c-1"), any(), eq("tok_visa"))).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void rejectedOrderReturns409() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)));
        order.reject(FailureCode.OUT_OF_STOCK, "Not enough stock");
        when(service.placeOrder(eq("c-1"), any(), eq("tok_visa"))).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.orderStatus").value("REJECTED"))
                .andExpect(jsonPath("$.detail").value("Not enough stock"));
    }

    @Test
    void failedOrderReturns503() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)));
        order.fail(FailureCode.PAYMENT_UNAVAILABLE, "timeout");
        when(service.placeOrder(eq("c-1"), any(), eq("tok_visa"))).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.orderId").value(order.getId().toString()))
                .andExpect(jsonPath("$.failureCode").value("PAYMENT_UNAVAILABLE"))
                .andExpect(jsonPath("$.type").value("https://incident-copilot.dev/problems/payment-unavailable"));
    }

    @Test
    void declinedPaymentReturns402() throws Exception {
        Order order = new Order("c-1", List.of(new OrderLine("SKU-MOUSE", 1)), "tok_decline");
        order.reject(FailureCode.PAYMENT_DECLINED, "Payment declined: card_declined");
        when(service.placeOrder(eq("c-1"), any(), eq("tok_decline"))).thenReturn(order);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("}]}", "}],\"paymentMethod\":\"tok_decline\"}")))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.failureCode").value("PAYMENT_DECLINED"));
    }

    @Test
    void cardNumberAsPaymentMethodReturns400() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("}]}", "}],\"paymentMethod\":\"4111111111111111\"}")))
                .andExpect(status().isBadRequest());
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
