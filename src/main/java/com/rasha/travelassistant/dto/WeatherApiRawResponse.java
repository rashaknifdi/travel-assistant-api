package com.rasha.travelassistant.dto;

import lombok.Data;

@Data
public class WeatherApiRawResponse {
    private Current current;
    private Location location;

    @Data
    public static class Current {
        private double temp_c;
        private Condition condition;
    }

    @Data
    public static class Condition {
        private String text;
    }

    @Data
    public static class Location {
        private double lat;
        private double lon;
    }
}
