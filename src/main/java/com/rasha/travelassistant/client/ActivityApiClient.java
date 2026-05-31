package com.rasha.travelassistant.client;

import com.rasha.travelassistant.dto.ActivityResponse;
import com.rasha.travelassistant.dto.GeoapifyRawResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Component
public class ActivityApiClient {

    private final WebClient activityWebClient;

    public ActivityApiClient(@Qualifier("activityWebClient") WebClient activityWebClient) {
        this.activityWebClient = activityWebClient;
    }

    public Flux<ActivityResponse> getActivities(String category, double lat, double lon) {

        return activityWebClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/")
                        .queryParam("categories", category)
                        .queryParam("filter", "circle:" + lon + "," + lat + ",5000")
                        .queryParam("limit", 20)
                        .queryParam("apiKey", System.getenv("ACTIVITY_API_KEY"))   // LÄGG TILL DETTA
                        .build()
                )
                .retrieve()
                .bodyToMono(GeoapifyRawResponse.class)
                .flatMapMany(raw -> Flux.fromIterable(raw.getFeatures()))
                .map(feature -> {
                    ActivityResponse a = new ActivityResponse();
                    a.setName(feature.getProperties().getName());
                    a.setAddress(feature.getProperties().getFormatted());
                    a.setCategory(category);
                    return a;
                });
    }

    @PostConstruct
    public void checkKey() {
        System.out.println("API KEY = " + System.getenv("ACTIVITY_API_KEY"));
    }

}
