package com.rasha.travelassistant.client;

import com.rasha.travelassistant.dto.WeatherApiRawResponse;
import com.rasha.travelassistant.dto.WeatherResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class WeatherApiClient {

    private final WebClient weatherWebClient;

    @Value("${weather.api.key}")
    private String apiKey;

    public WeatherApiClient(@Qualifier("weatherWebClient") WebClient weatherWebClient) {
        this.weatherWebClient = weatherWebClient;
    }

    public Mono<WeatherResponse> getWeather(String city) {
        return weatherWebClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/current.json")
                        .queryParam("key", apiKey)   // Labben kräver query-param
                        .queryParam("q", city)
                        .build()
                )
                .retrieve()
                .bodyToMono(WeatherApiRawResponse.class)
                .map(raw -> {
                    WeatherResponse w = new WeatherResponse();
                    w.setTemperature(raw.getCurrent().getTemp_c());
                    w.setCondition(raw.getCurrent().getCondition().getText());
                    w.setLat(raw.getLocation().getLat());
                    w.setLon(raw.getLocation().getLon());
                    return w;
                });
    }
}
