package com.bank.gateway;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Runs the gateway in front of a small stand-in service that answers 200 to everything. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityTests {

    static final String SECRET = "test-only-secret-that-is-long-enough-for-hs256";
    static HttpServer backend;

    @LocalServerPort
    int port;
    WebTestClient client;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) throws IOException {
        backend = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        backend.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        backend.start();
        String url = "http://localhost:" + backend.getAddress().getPort();
        for (String service : new String[]{"AUTH", "CUSTOMER", "ACCOUNT", "TRANSACTION"}) {
            registry.add(service + "_SERVICE_URL", () -> url);
        }
        registry.add("jwt.secret", () -> SECRET);
    }

    @AfterAll
    static void stop() {
        backend.stop(0);
    }

    @BeforeEach
    void connect() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void loginIsPublic() {
        expect(HttpMethod.POST, "/api/v1/auth/login", null, 200);
    }

    @Test
    void otherRoutesNeedAValidToken() {
        expect(HttpMethod.GET, "/api/v1/accounts/1", null, 401);
        expect(HttpMethod.GET, "/api/v1/accounts/1", "not-a-token", 401);
        expect(HttpMethod.GET, "/api/v1/accounts/1", token("USER", SECRET, 60), 200);
    }

    @Test
    void refusesExpiredAndForgedTokens() {
        expect(HttpMethod.GET, "/api/v1/accounts/1", token("USER", SECRET, -60), 401);
        expect(HttpMethod.GET, "/api/v1/accounts/1", token("ADMIN", "another-secret-that-is-long-enough-to-use", 60), 401);
    }

    @Test
    void onlyAdminsMayListEverythingOrDelete() {
        for (String role : new String[]{"USER", "ADMIN"}) {
            int expected = role.equals("ADMIN") ? 200 : 403;
            expect(HttpMethod.GET, "/api/v1/customers", token(role, SECRET, 60), expected);
            expect(HttpMethod.GET, "/api/v1/customers/", token(role, SECRET, 60), expected);
            expect(HttpMethod.DELETE, "/api/v1/accounts/1", token(role, SECRET, 60), expected);
        }
    }

    @Test
    void internalRoutesAreNotReachable() {
        expect(HttpMethod.POST, "/internal/movements", token("ADMIN", SECRET, 60), 404);
    }

    private void expect(HttpMethod method, String path, String token, int status) {
        client.method(method).uri(path)
                .headers(headers -> {
                    if (token != null) {
                        headers.setBearerAuth(token);
                    }
                })
                .exchange()
                .expectStatus().isEqualTo(status);
    }

    private String token(String role, String secret, int validSeconds) {
        return Jwts.builder().subject("tester").claim("role", role)
                .expiration(Date.from(Instant.now().plusSeconds(validSeconds)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
