package dev.incidentcopilot.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.incidentcopilot.payment.payment.Payment;
import dev.incidentcopilot.payment.payment.PaymentService;
import dev.incidentcopilot.payment.payment.PaymentTestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    static final String BODY = """
            {"orderId":"o-1","customerId":"c-1","amountCents":5998,"currency":"USD","paymentMethod":"tok_visa"}""";

    @Autowired MockMvc mvc;
    @MockitoBean PaymentService service;

    @Test
    void authorizedReturns201() throws Exception {
        Payment p = PaymentTestData.authorized("o-1");
        when(service.authorize(any())).thenReturn(p);

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AUTHORIZED"));
    }

    @Test
    void declinedReturns402Problem() throws Exception {
        Payment p = PaymentTestData.declined("o-1", "card_declined");
        when(service.authorize(any())).thenReturn(p);

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.declineReason").value("card_declined"));
    }

    @Test
    void cardNumberInsteadOfTokenIsRejected() throws Exception {
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("tok_visa", "4111111111111111")))
                .andExpect(status().isBadRequest());
    }
}
