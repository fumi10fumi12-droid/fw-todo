package com.example.todoapp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.todoapp.security.TodoUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private final TodoMapper mapper;
    public DashboardService(TodoMapper mapper) { this.mapper = mapper; }

    @Transactional(readOnly = true)
    @PreAuthorize("#userId == principal.id")
    public Map<String, Object> stats(long userId) {
        Map<String, Object> counts = mapper.dashboardCounts(userId);
        Map<LocalDate, Long> byDay = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int offset = 6; offset >= 0; offset--) byDay.put(today.minusDays(offset), 0L);
        for (Map<String, Object> row : mapper.dashboardCompletions(userId)) {
            Object rawDay = value(row, "day");
            LocalDate date = rawDay instanceof java.sql.Date sqlDate ? sqlDate.toLocalDate()
                    : rawDay instanceof LocalDate localDate ? localDate : LocalDate.parse(String.valueOf(rawDay));
            byDay.put(date, ((Number) value(row, "total")).longValue());
        }
        List<String> labels = byDay.keySet().stream().map(day -> day.format(DateTimeFormatter.ofPattern("M/d"))).toList();
        List<Long> completions = new ArrayList<>(byDay.values());
        List<Map<String, Object>> categoryRows = mapper.dashboardCategories(userId);
        List<String> categories = categoryRows.stream().map(row -> String.valueOf(value(row, "label"))).toList();
        List<Long> categoryCounts = categoryRows.stream().map(row -> ((Number) value(row, "total")).longValue()).toList();
        Map<LocalDate, Long> year = new LinkedHashMap<>();
        for (int offset = 364; offset >= 0; offset--) year.put(today.minusDays(offset), 0L);
        for (Map<String, Object> row : mapper.dashboardYearCompletions(userId)) {
            Object rawDay = value(row, "day");
            LocalDate date = rawDay instanceof java.sql.Date sqlDate ? sqlDate.toLocalDate()
                    : rawDay instanceof LocalDate localDate ? localDate : LocalDate.parse(String.valueOf(rawDay));
            year.put(date, number(value(row, "total")));
        }
        List<Map<String, Object>> heatmap = year.entrySet().stream()
                .map(entry -> Map.<String, Object>of("date", entry.getKey().toString(), "count", entry.getValue())).toList();
        long annualTotal = year.values().stream().mapToLong(Long::longValue).sum();
        long dailyMaximum = year.values().stream().mapToLong(Long::longValue).max().orElse(0);
        long activeDays = year.values().stream().filter(value -> value > 0).count();
        long completed = number(value(counts, "completed"));
        long incomplete = number(value(counts, "incomplete"));
        return Map.ofEntries(Map.entry("total", number(value(counts, "total"))),
                Map.entry("completed", completed), Map.entry("incomplete", incomplete),
                Map.entry("overdue", number(value(counts, "overdue"))), Map.entry("days", labels),
                Map.entry("dailyCompleted", completions), Map.entry("categories", categories),
                Map.entry("categoryCounts", categoryCounts), Map.entry("statusCounts", List.of(incomplete, completed)),
                Map.entry("heatmap", heatmap), Map.entry("annualTotal", annualTotal),
                Map.entry("dailyMaximum", dailyMaximum), Map.entry("activeDays", activeDays));
    }

    private static Object value(Map<String, Object> row, String key) {
        return row.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(key))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    private static long number(Object value) { return value instanceof Number number ? number.longValue() : 0L; }
}
