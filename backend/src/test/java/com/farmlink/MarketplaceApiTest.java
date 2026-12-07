package com.farmlink;

import com.farmlink.model.*;
import com.farmlink.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:farmlink;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.mail.host=127.0.0.1",
        "spring.mail.port=1",
        "app.frontend-url=http://localhost:5173",
        "app.login.max-attempts=3",
        "app.login.lock-minutes=15",
        "app.paymongo.secret-key=sk_test_dummy",
        "app.paymongo.methods=card",
        "app.paymongo.connect-timeout-ms=500",
        "app.paymongo.read-timeout-ms=500"
})
@AutoConfigureMockMvc
class MarketplaceApiTest {

    private static final String PASSWORD = "Password123";
    private static final HttpServer PAYMONGO = startStub();
    private static volatile long stubDelayMs;
    private static volatile int stubStatus = 200;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired CartItemRepository cartItems;
    @Autowired PasswordResetTokenRepository tokens;
    @Autowired PasswordEncoder encoder;

    private User farmer;
    private User otherFarmer;
    private User buyer;
    private User otherBuyer;
    private Product tomatoes;

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/checkout_sessions", exchange -> {
                try {
                    Thread.sleep(stubDelayMs);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                exchange.getRequestBody().readAllBytes();
                byte[] body = ("{\"data\":{\"id\":\"cs_test_1\",\"attributes\":{"
                        + "\"checkout_url\":\"https://checkout.example/cs_test_1\",\"payments\":[]}}}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(stubStatus, body.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
            });
            server.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                return t;
            }));
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void payMongoUrl(DynamicPropertyRegistry registry) {
        registry.add("app.paymongo.base-url",
                () -> "http://127.0.0.1:" + PAYMONGO.getAddress().getPort() + "/v1");
    }

    @AfterAll
    static void stopStub() {
        PAYMONGO.stop(0);
    }

    @BeforeEach
    void setUp() {
        stubDelayMs = 0;
        stubStatus = 200;
        cartItems.deleteAll();
        orders.deleteAll();
        products.deleteAll();
        tokens.deleteAll();
        users.deleteAll();
        farmer = account("farmer@example.com", Role.FARMER);
        otherFarmer = account("farmer2@example.com", Role.FARMER);
        buyer = account("buyer@example.com", Role.BUYER);
        otherBuyer = account("buyer2@example.com", Role.BUYER);
        tomatoes = product(farmer, "Tomatoes", "50.00", 10);
    }

    @Test
    void createListing_validRequest_returns201() throws Exception {
        mvc.perform(post("/api/farmer/products").with(as(farmer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(listing("Carrots", 25, 5))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Carrots"));
    }

    @Test
    void createListing_negativeStock_returns400() throws Exception {
        mvc.perform(post("/api/farmer/products").with(as(farmer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(listing("Carrots", 25, -1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }

    @Test
    void listOrders_noSession_returns401() throws Exception {
        mvc.perform(get("/api/buyer/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void farmerEndpoint_asBuyer_returns403() throws Exception {
        mvc.perform(get("/api/farmer/products").with(as(buyer)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateListing_otherFarmer_returns404() throws Exception {
        mvc.perform(put("/api/farmer/products/" + tomatoes.getId()).with(as(otherFarmer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(listing("Hijacked", 1, 1))))
                .andExpect(status().isNotFound());
        assertThat(products.findById(tomatoes.getId()).orElseThrow().getName()).isEqualTo("Tomatoes");
    }

    @Test
    void cancelOrder_otherBuyer_returns404() throws Exception {
        long orderId = placeOrder(2);
        mvc.perform(post("/api/buyer/orders/" + orderId + "/cancel").with(as(otherBuyer)).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void checkout_validCart_deductsStockAndEmptiesCart() throws Exception {
        placeOrder(3);
        assertThat(products.findById(tomatoes.getId()).orElseThrow().getQuantity()).isEqualTo(7);
        assertThat(cartItems.count()).isZero();
    }

    @Test
    void checkout_submittedTwice_secondReturns409() throws Exception {
        placeOrder(1);
        mvc.perform(post("/api/buyer/orders").with(as(buyer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("deliveryAddress", "Cebu City", "expectedTotal", 50))))
                .andExpect(status().isConflict());
        assertThat(orders.count()).isEqualTo(1);
    }

    @Test
    void checkout_priceChanged_returns409AndKeepsStock() throws Exception {
        addToCart(2);
        Product p = products.findById(tomatoes.getId()).orElseThrow();
        p.setPrice(new BigDecimal("60.00"));
        products.save(p);
        mvc.perform(post("/api/buyer/orders").with(as(buyer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("deliveryAddress", "Cebu City", "expectedTotal", 100))))
                .andExpect(status().isConflict());
        assertThat(products.findById(tomatoes.getId()).orElseThrow().getQuantity()).isEqualTo(10);
        assertThat(orders.count()).isZero();
    }

    @Test
    void addToCart_moreThanStock_returns409() throws Exception {
        mvc.perform(put("/api/buyer/cart/" + tomatoes.getId()).with(as(buyer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("quantity", 11))))
                .andExpect(status().isConflict());
    }

    @Test
    void pay_providerAvailable_returnsCheckoutUrl() throws Exception {
        long orderId = placeOrder(1);
        mvc.perform(post("/api/buyer/orders/" + orderId + "/payment").with(as(buyer)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkoutUrl").value("https://checkout.example/cs_test_1"));
    }

    @Test
    void pay_providerError_returns503AndOrderSurvives() throws Exception {
        long orderId = placeOrder(1);
        stubStatus = 500;
        mvc.perform(post("/api/buyer/orders/" + orderId + "/payment").with(as(buyer)).with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.trace").doesNotExist());
        assertThat(orders.findById(orderId).orElseThrow().getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
    }

    @Test
    void pay_providerTooSlow_returns503() throws Exception {
        long orderId = placeOrder(1);
        stubDelayMs = 1500;
        mvc.perform(post("/api/buyer/orders/" + orderId + "/payment").with(as(buyer)).with(csrf()))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void forgotPassword_mailServerDown_returns503() throws Exception {
        mvc.perform(post("/api/auth/forgot-password").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", "buyer@example.com"))))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void login_repeatedFailures_returns429() throws Exception {
        String wrong = body(Map.of("email", "otherlogin@example.com", "password", "Wrong1234"));
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(wrong))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void changePassword_signsOutOtherSessions() throws Exception {
        MockHttpSession first = login(buyer.getEmail());
        MockHttpSession second = login(buyer.getEmail());
        mvc.perform(post("/api/profile/password").session(first).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("currentPassword", PASSWORD, "newPassword", "Changed1234",
                                "confirmNewPassword", "Changed1234"))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/profile").session(second)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profile").session(first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void cors_unknownOrigin_isRejected() throws Exception {
        mvc.perform(options("/api/buyer/orders")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private void addToCart(int quantity) throws Exception {
        mvc.perform(put("/api/buyer/cart/" + tomatoes.getId()).with(as(buyer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("quantity", quantity))))
                .andExpect(status().isOk());
    }

    private long placeOrder(int quantity) throws Exception {
        addToCart(quantity);
        String response = mvc.perform(post("/api/buyer/orders").with(as(buyer)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("deliveryAddress", "Cebu City", "expectedTotal", 50 * quantity))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get(0).get("id").asLong();
    }

    private static RequestPostProcessor as(User account) {
        return user(account.getEmail()).roles(account.getRole().name());
    }

    private String body(Object value) throws Exception {
        return json.writeValueAsString(value);
    }

    private static Map<String, Object> listing(String name, int price, int quantity) {
        return Map.of("name", name, "category", "VEGETABLES", "price", price, "unit", "kg", "quantity", quantity);
    }

    private User account(String email, Role role) {
        User u = new User();
        u.setFullName("Test User");
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRole(role);
        if (role == Role.FARMER) {
            u.setFarmName("Test Farm");
            u.setFarmLocation("Cebu");
        } else {
            u.setBuyerType(BuyerType.values()[0]);
        }
        return users.save(u);
    }

    private Product product(User owner, String name, String price, int quantity) {
        Product p = new Product();
        p.setFarmer(owner);
        p.setName(name);
        p.setCategory(ProductCategory.VEGETABLES);
        p.setPrice(new BigDecimal(price));
        p.setUnit("kg");
        p.setQuantity(quantity);
        return products.save(p);
    }
}
