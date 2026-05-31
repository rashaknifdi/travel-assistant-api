package com.rasha.travelassistant.controller;


import com.rasha.travelassistant.dto.RecommendationResponse;
import com.rasha.travelassistant.service.RecommendationService;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public Mono<RecommendationResponse> getRecommendations(@RequestParam String location) {
        return recommendationService.getRecommendations(location.trim());
    }

}

