package com.example.todoapp.api;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class WeatherClient {

    private static final String FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=35.7224&longitude=140.0999&timezone=Asia/Tokyo"
            + "&daily=weather_code&forecast_days=7";

    private final RestClient restClient = createRestClient();

    public WeatherResult fetchWeather(LocalDate from, LocalDate to) {
        Forecast forecast;
        try {
            forecast = restClient.get()
                    .uri(FORECAST_URL)
                    .retrieve()
                    .body(Forecast.class);
        } catch (RestClientException exception) {
            return new WeatherResult(Map.of(), true);
        }
        if (forecast == null || forecast.daily() == null) {
            return new WeatherResult(Map.of(), true);
        }

        List<LocalDate> dates = forecast.daily().time();
        List<Integer> codes = forecast.daily().weatherCodes();
        if (dates == null || codes == null || dates.size() != codes.size()) {
            return new WeatherResult(Map.of(), true);
        }

        Map<String, String> weather = new LinkedHashMap<>();
        for (int i = 0; i < dates.size(); i++) {
            LocalDate date = dates.get(i);
            Integer code = codes.get(i);
            if (date == null || code == null
                    || (from != null && date.isBefore(from))
                    || (to != null && date.isAfter(to))) {
                continue;
            }
            String label = weatherLabel(code);
            if (label != null) {
                weather.put(date.toString(), label);
            }
        }
        return new WeatherResult(weather, false);
    }

    private static String weatherLabel(int code) {
        return switch (code) {
            case 0, 1 -> "晴れ";
            case 2, 3 -> "曇り";
            case 45, 48 -> "霧";
            case 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "雨";
            case 71, 73, 75, 77, 85, 86 -> "雪";
            case 95, 96, 97, 99 -> "雷雨";
            default -> null;
        };
    }

    private static RestClient createRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().requestFactory(requestFactory).build();
    }

    public record WeatherResult(Map<String, String> weather, boolean unavailable) {
    }

    private record Forecast(Daily daily) {
    }

    private record Daily(List<LocalDate> time, @JsonProperty("weather_code") List<Integer> weatherCodes) {
    }
}
