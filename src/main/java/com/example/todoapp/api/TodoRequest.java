package com.example.todoapp.api;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TodoRequest {
    @NotBlank(message = "{validation.todo.title.required}")
    @Size(max = 255, message = "{validation.todo.title.size}")
    private String title;

    @Size(max = 255, message = "{validation.todo.detail.size}")
    private String detail;

    @NotBlank(message = "{validation.todo.category.required}")
    private String category;

    @NotNull(message = "{validation.todo.priority.required}")
    @Min(value = 1, message = "{validation.todo.priority.range}")
    @Max(value = 3, message = "{validation.todo.priority.range}")
    private Integer priority;

    private LocalDate dueDate;
    private Boolean completed;
}
