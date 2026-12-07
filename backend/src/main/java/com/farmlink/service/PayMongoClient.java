package com.farmlink.service;

import com.farmlink.exception.ExternalServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class PayMongoClient {

    public record Session(String id, String checkoutUrl) {}

    public record SessionState(String checkoutUrl, boolean paid) {}

    private static final Logger log = LoggerFactory.getLogger(PayMongoClient.class);
    private static final String UNAVAILABLE =
            "Online payment is unavailable right now. Your order is saved: try again later or pay the farmer directly.";

    private final RestClient http;
    private final boolean configured;
    private final List<String> methods;

    public PayMongoClient(@Value("${app.paymongo.secret-key}") String secretKey,
                          @Value("${app.paymongo.base-url}") String baseUrl,
                          @Value("${app.paymongo.methods}") List<String> methods,
                          @Value("${app.paymongo.connect-timeout-ms}") long connectTimeoutMs,
                          @Value("${app.paymongo.read-timeout-ms}") long readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        this.configured = !secretKey.isBlank();
        this.methods = methods;
        this.http = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeaders(h -> h.setBasicAuth(secretKey, ""))
                .build();
    }

    public Session createSession(String reference, long amountInCentavos, String successUrl, String cancelUrl) {
        requireConfigured();
        Map<String, Object> attributes = Map.of(
                "line_items", List.of(Map.of(
                        "name", reference,
                        "amount", amountInCentavos,
                        "currency", "PHP",
                        "quantity", 1)),
                "payment_method_types", methods,
                "description", reference,
                "reference_number", reference,
                "success_url", successUrl,
                "cancel_url", cancelUrl);
        try {
            JsonNode body = http.post()
                    .uri("/checkout_sessions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("data", Map.of("attributes", attributes)))
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode data = body == null ? null : body.path("data");
            String id = data == null ? "" : data.path("id").asText("");
            String url = data == null ? "" : data.path("attributes").path("checkout_url").asText("");
            if (id.isEmpty() || url.isEmpty()) {
                log.error("PayMongo returned an unexpected response while creating {}", reference);
                throw new ExternalServiceException(UNAVAILABLE);
            }
            return new Session(id, url);
        } catch (RestClientException ex) {
            log.error("PayMongo checkout creation failed for {}: {}", reference, ex.getMessage());
            throw new ExternalServiceException(UNAVAILABLE);
        }
    }

    public SessionState findSession(String sessionId) {
        requireConfigured();
        try {
            JsonNode body = http.get()
                    .uri("/checkout_sessions/{id}", sessionId)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null || body.path("data").path("id").asText("").isEmpty()) {
                log.error("PayMongo returned an unexpected response for session {}", sessionId);
                throw new ExternalServiceException(UNAVAILABLE);
            }
            JsonNode attributes = body.path("data").path("attributes");
            boolean paid = false;
            for (JsonNode payment : attributes.path("payments")) {
                if ("paid".equals(payment.path("attributes").path("status").asText())) {
                    paid = true;
                }
            }
            return new SessionState(attributes.path("checkout_url").asText(""), paid);
        } catch (RestClientException ex) {
            log.error("PayMongo status check failed for session {}: {}", sessionId, ex.getMessage());
            throw new ExternalServiceException(UNAVAILABLE);
        }
    }

    private void requireConfigured() {
        if (!configured) {
            log.error("PayMongo is not configured: set PAYMONGO_SECRET_KEY");
            throw new ExternalServiceException(UNAVAILABLE);
        }
    }
}
