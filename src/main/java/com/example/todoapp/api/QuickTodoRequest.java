package com.example.todoapp.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuickTodoRequest(
        @NotBlank(message = "{validation.todo.title.required}")
        @Size(max = 255, message = "{validation.todo.title.size}") String title) {
}
