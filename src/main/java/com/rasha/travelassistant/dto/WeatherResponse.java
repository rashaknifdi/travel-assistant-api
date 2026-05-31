package com.rasha.travelassistant.dto;

import lombok.Data;

@Data
public class WeatherResponse {
    private String condition;
    private double temperature;
    private double lat;
    private double lon;
}

