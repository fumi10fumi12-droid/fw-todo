package com.example.todoapp.api;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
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
    public Map<String, String> getHolidays(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate to) {
        Map<String, String> holidays = holidayClient.fetchHolidays();
        if (from == null && to == null) {
            return holidays;
        }

        Map<String, String> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, String> holiday : holidays.entrySet()) {
            LocalDate date = LocalDate.parse(holiday.getKey());
            if ((from == null || !date.isBefore(from))
                    && (to == null || !date.isAfter(to))) {
                filtered.put(holiday.getKey(), holiday.getValue());
            }
        }
        return filtered;
    }
}
