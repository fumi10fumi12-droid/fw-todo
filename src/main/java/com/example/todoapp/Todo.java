package com.example.todoapp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class Todo {
    private Long id;
    private Long userId;
    private Long parentId;
    private List<Todo> subtasks = new ArrayList<>();

    @NotBlank(message = "{validation.todo.title.required}")
    @Size(max = 255, message = "{validation.todo.title.size}")
    private String title;

    @Size(max = 255, message = "{validation.todo.detail.size}")
    private String detail;

    @NotBlank(message = "{validation.todo.category.required}")
    private String category;

    @NotNull(message = "{validation.todo.priority.required}")
    private Priority priority;
    private Boolean pinned;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    private Boolean completed;
    private LocalDateTime completedAt;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer estimatedMinutes;
    private Integer actualMinutes;
    private Boolean archived;
    private LocalDateTime archivedAt;
}
