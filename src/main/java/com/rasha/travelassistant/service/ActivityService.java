package com.rasha.travelassistant.service;

import com.rasha.travelassistant.client.ActivityApiClient;
import com.rasha.travelassistant.dto.ActivityResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ActivityService {

    private final ActivityApiClient activityApiClient;

    public ActivityService(ActivityApiClient activityApiClient) {
        this.activityApiClient = activityApiClient;
    }

    @Retry(name = "activityRetry")
    @CircuitBreaker(name = "activityCircuitBreaker", fallbackMethod = "fallbackActivities")
    public Flux<ActivityResponse> getActivities(String category, double lat, double lon) {
        return activityApiClient.getActivities(category, lat, lon);
    }

    public Flux<ActivityResponse> fallbackActivities(String category, double lat, double lon, Throwable ex) {

        ActivityResponse fallback = new ActivityResponse();
        fallback.setName("Take a walk");
        fallback.setCategory("outdoor");
        fallback.setAddress("Anywhere nearby");

        return Flux.just(fallback);
    }
}
