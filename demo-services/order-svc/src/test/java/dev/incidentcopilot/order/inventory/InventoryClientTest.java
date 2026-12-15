package dev.incidentcopilot.order.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.incidentcopilot.order.order.OrderLine;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class InventoryClientTest {

    MockRestServiceServer server;
    InventoryClient client;
    List<OrderLine> lines = List.of(new OrderLine("SKU-WEBCAM", 9));

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://inventory");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new InventoryClient(builder.build(), new ObjectMapper());
    }

    @Test
    void returnsReservationIdOnSuccess() {
        UUID id = UUID.randomUUID();
        server.expect(requestTo("http://inventory/api/v1/reservations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.orderId").value("o-1"))
                .andExpect(jsonPath("$.lines[0].sku").value("SKU-WEBCAM"))
                .andRespond(withSuccess("{\"id\":\"" + id + "\",\"status\":\"ACTIVE\",\"totalCents\":899}", MediaType.APPLICATION_JSON));

        assertThat(client.reserve("o-1", lines)).isEqualTo(new Reservation(id, 899));
        server.verify();
    }

    @Test
    void conflictBecomesStockUnavailableWithInventoryMessage() {
        server.expect(requestTo("http://inventory/api/v1/reservations"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"title\":\"Insufficient stock\",\"detail\":\"Not enough stock for SKU-WEBCAM\"}"));

        assertThatThrownBy(() -> client.reserve("o-1", lines))
                .isInstanceOf(StockUnavailableException.class)
                .hasMessage("Not enough stock for SKU-WEBCAM");
    }

    @Test
    void serverErrorBecomesInventoryUnavailable() {
        server.expect(requestTo("http://inventory/api/v1/reservations")).andRespond(withServerError());

        assertThatThrownBy(() -> client.reserve("o-1", lines))
                .isInstanceOf(InventoryUnavailableException.class)
                .hasMessageStartingWith("inventory-svc call failed: InternalServerError");
    }
}
