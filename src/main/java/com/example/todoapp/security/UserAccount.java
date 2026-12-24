package com.example.todoapp.security;

import java.time.LocalDateTime;

public record UserAccount(long id, String username, String role, boolean enabled, LocalDateTime updatedAt) {
}
