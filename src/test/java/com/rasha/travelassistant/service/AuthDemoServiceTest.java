package com.rasha.travelassistant.service;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.test.StepVerifier;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AuthDemoServiceTest {

    static MockWebServer mockWebServer;

    @BeforeAll
    static void setup() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
    }

    @AfterAll
    static void shutdown() throws IOException {
        mockWebServer.shutdown();
    }

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("httpbin.api.base-url", () -> mockWebServer.url("/").toString());
    }

    @Autowired
    private AuthDemoService authDemoService;

    @Test
    void testBearerHeaderIsSent() throws Exception {

        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"authenticated\": true}")
                .addHeader("Content-Type", "application/json"));

        StepVerifier.create(authDemoService.demoBearerCall())
                .expectNextMatches(body -> body.contains("authenticated"))
                .verifyComplete();

        var request = mockWebServer.takeRequest();
        assertEquals("Bearer DEMO_TOKEN_123", request.getHeader("Authorization"));
    }
}
