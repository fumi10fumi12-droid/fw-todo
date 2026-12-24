package com.example.todoapp;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class SmartDateParser {

    public LocalDate parse(String input) {
        String value = input == null ? "" : input.strip();
        LocalDate today = LocalDate.now();
        if (value.isEmpty()) return null;
        if (SmartDatePattern.TODAY.matches(value)) return today;
        if (SmartDatePattern.TOMORROW.matches(value)) return today.plusDays(1);
        if (SmartDatePattern.RELATIVE_DAYS.matches(value)) return today.plusDays(Long.parseLong(value.replace("日後", "")));
        if (SmartDatePattern.ISO.matches(value)) return LocalDate.parse(value);
        if (SmartDatePattern.NEXT_WEEKDAY.matches(value)) {
            DayOfWeek day = Map.of("月", DayOfWeek.MONDAY, "火", DayOfWeek.TUESDAY,
                    "水", DayOfWeek.WEDNESDAY, "木", DayOfWeek.THURSDAY, "金", DayOfWeek.FRIDAY,
                    "土", DayOfWeek.SATURDAY, "日", DayOfWeek.SUNDAY).get(value.substring(2, 3));
            return today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).with(TemporalAdjusters.nextOrSame(day));
        }
        if (SmartDatePattern.MONTH_DAY.matches(value)) {
            String[] parts = value.replace("月", "/").replace("日", "").split("/");
            return monthDay(today, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        if (SmartDatePattern.SLASH_MONTH_DAY.matches(value)) {
            String[] parts = value.split("/");
            return monthDay(today, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        throw new IllegalArgumentException("Unsupported date input");
    }

    private LocalDate monthDay(LocalDate today, int month, int day) {
        LocalDate parsed = LocalDate.of(today.getYear(), month, day);
        return parsed.isBefore(today) ? parsed.plusYears(1) : parsed;
    }
}
