package com.rasha.travelassistant.dto;

import lombok.Data;

import java.util.List;

@Data
public class RecommendationResponse {
    private String city;
    private String weatherCondition;
    private double temperature;
    private List<ActivityResponse> activities;
}

