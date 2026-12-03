package com.petmin.learn.store;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Component
class MercadoPagoClient {
    private final RestClient api;
    private final boolean configured;
    private volatile String testSellerId;

    MercadoPagoClient(RestClient.Builder builder, @Value("${petmin.store.mp-test-token:}") String token) {
        configured = !token.isBlank();
        var requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4)).build());
        requests.setReadTimeout(Duration.ofSeconds(8));
        api = builder.baseUrl("https://api.mercadopago.com").requestFactory(requests)
                .defaultHeaders(headers -> {
                    if (configured) headers.setBearerAuth(token);
                }).build();
    }

    boolean configured() {
        return configured;
    }

    record Order(String id, String reference, String currency, BigDecimal amount, BigDecimal paid,
                 String status, String detail, String checkoutUrl) {}

    Order create(String id, String title, BigDecimal amount) {
        requireTestSeller();
        var body = Map.of("type", "online", "processing_mode", "manual", "capture_mode", "automatic_async",
                "total_amount", amount.toPlainString(), "external_reference", id, "expiration_time", "PT30M",
                "items", List.of(Map.of("title", title, "quantity", 1, "unit_price", amount.toPlainString())));
        try {
            return parse(api.post().uri("/v1/orders").header("X-Idempotency-Key", id).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class));
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    Order fetch(String id) {
        requireTestSeller();
        if (!isTestOrder(id)) throw new ResponseStatusException(BAD_REQUEST, "Identificador de prueba de Mercado Pago inválido.");
        try {
            return parse(api.get().uri("/v1/orders/{id}", id).retrieve().body(JsonNode.class));
        } catch (RestClientException exception) {
            throw unavailable();
        }
    }

    static boolean isTestOrder(String id) {
        return id != null && id.matches("ORDTST[A-Z0-9]{10,58}");
    }

    static boolean isCheckoutUrl(String url) {
        if (url == null || url.length() > 2048) return false;
        try {
            var location = URI.create(url);
            return "https".equals(location.getScheme()) && "www.mercadopago.com.pe".equals(location.getHost())
                    && location.getUserInfo() == null && location.getPort() == -1
                    && "/checkout/v1/redirect".equals(location.getPath());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void requireTestSeller() {
        if (!configured) throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Mercado Pago de prueba no está configurado.");
        if (testSellerId != null) return;
        JsonNode seller;
        try {
            seller = api.get().uri("/users/me").retrieve().body(JsonNode.class);
        } catch (RestClientException exception) {
            throw unavailable();
        }
        if (seller == null || !seller.path("site_id").asText().equals("MPE") || !seller.path("id").asText().matches("[0-9]+")
                || StreamSupport.stream(seller.path("tags").spliterator(), false).noneMatch(tag -> tag.asText().equals("test_user"))) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Configura un vendedor de prueba de Mercado Pago Perú.");
        }
        testSellerId = seller.path("id").asText();
    }

    private Order parse(JsonNode value) {
        if (value == null || !isTestOrder(value.path("id").asText()) || !testSellerId.equals(value.path("user_id").asText())) {
            throw unavailable();
        }
        try {
            return new Order(value.path("id").asText(), value.path("external_reference").asText(), value.path("currency").asText(),
                    new BigDecimal(value.path("total_amount").asText()), paidAmount(value),
                    value.path("status").asText(), value.path("status_detail").asText(), value.path("checkout_url").asText(null));
        } catch (NumberFormatException exception) {
            throw unavailable();
        }
    }

    private static BigDecimal paidAmount(JsonNode order) {
        var paid = order.path("total_paid_amount");
        if (!paid.isMissingNode() && !paid.isNull()) return new BigDecimal(paid.asText());
        return StreamSupport.stream(order.path("transactions").path("payments").spliterator(), false)
                .filter(payment -> "processed".equals(payment.path("status").asText())
                        && "accredited".equals(payment.path("status_detail").asText()))
                .map(payment -> new BigDecimal(payment.path("amount").asText()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(BAD_GATEWAY, "No se pudo verificar la orden con Mercado Pago. Intenta nuevamente.");
    }
}
