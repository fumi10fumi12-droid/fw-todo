package com.example.todoapp;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public record CountdownDto(Long todoId, String title, String deadline, long remainingMillis, String urgencyLevel,
        boolean dueToday) {
    public static CountdownDto from(Todo todo, ZonedDateTime now) {
        ZonedDateTime due = todo.getDueDate().plusDays(1).atStartOfDay(ZoneId.of("Asia/Tokyo")).minusNanos(1);
        long remaining = Duration.between(now, due).toMillis();
        String urgency = remaining <= Duration.ofHours(24).toMillis() ? "red"
                : remaining <= Duration.ofDays(3).toMillis() ? "yellow" : "green";
        return new CountdownDto(todo.getId(), todo.getTitle(), due.toInstant().toString(), remaining, urgency,
                todo.getDueDate().equals(now.toLocalDate()));
    }
}
