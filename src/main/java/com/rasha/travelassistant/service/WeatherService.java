package com.rasha.travelassistant.service;

import com.rasha.travelassistant.client.WeatherApiClient;
import com.rasha.travelassistant.dto.WeatherResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class WeatherService {

    private final WeatherApiClient weatherApiClient;

    public WeatherService(WeatherApiClient weatherApiClient) {
        this.weatherApiClient = weatherApiClient;
    }

    @Retry(name = "weatherRetry")
    @CircuitBreaker(name = "weatherCircuitBreaker", fallbackMethod = "fallbackWeather")
    public Mono<WeatherResponse> getWeather(String city) {
        return weatherApiClient.getWeather(city);
    }

    public Mono<WeatherResponse> fallbackWeather(String city, Throwable ex) {
        WeatherResponse fallback = new WeatherResponse();
        fallback.setCondition("Sunny");
        fallback.setTemperature(20.0);
        return Mono.just(fallback);
    }
}
