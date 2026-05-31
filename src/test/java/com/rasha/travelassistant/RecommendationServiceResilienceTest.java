package com.rasha.travelassistant;

import com.rasha.travelassistant.service.RecommendationService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.test.StepVerifier;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class RecommendationServiceResilienceTest {

    private static MockWebServer weatherMockServer;
    private static MockWebServer activityMockServer;

    @BeforeAll
    static void startServers() throws IOException {
        weatherMockServer = new MockWebServer();
        weatherMockServer.start();

        activityMockServer = new MockWebServer();
        activityMockServer.start();
    }

    @AfterAll
    static void stopServers() throws IOException {
        weatherMockServer.shutdown();
        activityMockServer.shutdown();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("weather.api.base-url", () -> weatherMockServer.url("/").toString());
        registry.add("activity.api.base-url", () -> activityMockServer.url("/").toString());
    }

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetState() {
        circuitBreakerRegistry.circuitBreaker("weatherCircuitBreaker").reset();
        circuitBreakerRegistry.circuitBreaker("activityCircuitBreaker").reset();
    }

    @Test
    @Order(0)
    @DisplayName("Happy Path: Weather + Activity API return correct data")
    void testHappyPath() {

        // Weather API returns valid data
        weatherMockServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"current\": {\"temp_c\": 15.5, \"condition\": {\"text\": \"Cloudy\"}}, \"location\": {\"lat\": 55.6, \"lon\": 13.0}}"));

        // Activity API returns valid data
        activityMockServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"features\": [{\"properties\": {\"name\": \"Folkets Park\", \"formatted\": \"Malmö\"}}]}"));

        StepVerifier.create(recommendationService.getRecommendations("Malmö"))
                .assertNext(response -> {
                    assertEquals("Cloudy", response.getWeatherCondition());
                    assertEquals(15.5, response.getTemperature());
                    assertEquals(1, response.getActivities().size());
                    assertEquals("Folkets Park", response.getActivities().get(0).getName());
                })
                .verifyComplete();
    }

    @Test
    @Order(1)
    @DisplayName("Test Weather Fallback: Return 'Sunny' when Weather API fails")
    void testWeatherFallbackWhenApiFails() {
        // Enqueue 3 errors for weather because of Retry(max-attempts=3)
        for (int i = 0; i < 3; i++) {
            weatherMockServer.enqueue(new MockResponse().setResponseCode(500));
        }

        // Enqueue success for activity
        activityMockServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"features\": [{\"properties\": {\"name\": \"Museum\", \"formatted\": \"123 St\"}}]}"));

        StepVerifier.create(recommendationService.getRecommendations("Malmö"))
                .assertNext(response -> {
                    assertEquals("Sunny", response.getWeatherCondition());
                    assertEquals(20.0, response.getTemperature());
                    assertFalse(response.getActivities().isEmpty());
                })
                .verifyComplete();
    }

    @Test
    @Order(2)
    @DisplayName("Test Activity Fallback: Return default activities when Activity API fails")
    void testActivityFallbackWhenApiFails() {
        // Enqueue success for weather
        weatherMockServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"current\": {\"temp_c\": 10.0, \"condition\": {\"text\": \"Rainy\"}}, \"location\": {\"lat\": 59.3, \"lon\": 18.0}}"));

        // Enqueue 3 errors for activity because of Retry
        for (int i = 0; i < 3; i++) {
            activityMockServer.enqueue(new MockResponse().setResponseCode(500));
        }

        StepVerifier.create(recommendationService.getRecommendations("Stockholm"))
                .assertNext(response -> {
                    assertEquals("Rainy", response.getWeatherCondition());
                    assertEquals(1, response.getActivities().size());
                    assertEquals("Take a walk", response.getActivities().get(0).getName());
                })
                .verifyComplete();
    }

    @Test
    @Order(3)
    @DisplayName("Test Circuit Breaker: Should open after failures and return fallback immediately")
    void testCircuitBreakerOpens() {
        // We need 5 calls to fail. Each call retries 3 times.
        // So 5 * 3 = 15 failures enqueued.
        for (int i = 0; i < 15; i++) {
            weatherMockServer.enqueue(new MockResponse().setResponseCode(500));
        }
        
        // Enqueue success for activity API for the 5 calls that follow weather fallback
        for (int i = 0; i < 5; i++) {
            activityMockServer.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("{\"features\": []}"));
        }

        // Trigger 5 failures
        for (int i = 0; i < 5; i++) {
            recommendationService.getRecommendations("Stockholm").block();
        }

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("weatherCircuitBreaker");
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        // Now an immediate call should return fallback without even hitting the mock server
        // This call will ALSO hit the activity server because weather fallback is "Sunny"
        activityMockServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"features\": []}"));

        long start = System.currentTimeMillis();
        StepVerifier.create(recommendationService.getRecommendations("Stockholm"))
                .assertNext(response -> assertEquals("Sunny", response.getWeatherCondition()))
                .verifyComplete();
        long duration = System.currentTimeMillis() - start;

        // OPEN circuit should be extremely fast (near 0ms)
        assertTrue(duration < 100, "Circuit breaker should return fallback instantly when OPEN");
    }
}
