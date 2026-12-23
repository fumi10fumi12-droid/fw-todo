package com.example.todoapp.api;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/holidays")
public class HolidayApiController {

    private final HolidayClient holidayClient;

    public HolidayApiController(HolidayClient holidayClient) {
        this.holidayClient = holidayClient;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getHolidays(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
        HolidayClient.HolidayResult result = holidayClient.fetchHolidays();
        Map<String, String> holidays = result.holidays();
        if (from == null && to == null) {
            return holidayResponse(holidays, result.unavailable());
        }

        Map<String, String> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, String> holiday : holidays.entrySet()) {
            LocalDate date = LocalDate.parse(holiday.getKey());
            if ((from == null || !date.isBefore(from))
                    && (to == null || !date.isAfter(to))) {
                filtered.put(holiday.getKey(), holiday.getValue());
            }
        }
        return holidayResponse(filtered, result.unavailable());
    }

    private ResponseEntity<Map<String, String>> holidayResponse(
            Map<String, String> holidays, boolean unavailable) {
        if (unavailable) {
            return ResponseEntity.ok()
                    .header("X-Holidays-Unavailable", "true")
                    .body(holidays);
        }
        return ResponseEntity.ok(holidays);
    }
}
