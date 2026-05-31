package com.rasha.travelassistant.service;

import com.rasha.travelassistant.dto.ActivityResponse;
import com.rasha.travelassistant.dto.RecommendationResponse;
import com.rasha.travelassistant.dto.WeatherResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
public class RecommendationService {

    private final WeatherService weatherService;
    private final ActivityService activityService;

    public RecommendationService(WeatherService weatherService, ActivityService activityService) {
        this.weatherService = weatherService;
        this.activityService = activityService;
    }

    public Mono<RecommendationResponse> getRecommendations(String city) {

        return weatherService.getWeather(city)
                .flatMap(weather -> {


                    return activityService
                            .getActivities(mapWeatherToCategory(weather), weather.getLat(), weather.getLon())
                            .collectList()
                            .map(activities -> buildResponse(city, weather, activities));
                });

    }

    private String mapWeatherToCategory(WeatherResponse weather) {
        String condition = weather.getCondition().toLowerCase();
        if (condition.contains("rain") || condition.contains("snow") || condition.contains("thunder")) {
            return "entertainment.museum";
        }
        return "tourism.sights";
    }

    private RecommendationResponse buildResponse(
            String city,
            WeatherResponse weather,
            List<ActivityResponse> activities
    ) {
        RecommendationResponse response = new RecommendationResponse();
        response.setCity(city);
        response.setWeatherCondition(weather.getCondition());
        response.setTemperature(weather.getTemperature());
        response.setActivities(activities);
        return response;
    }
}
