package com.example.todoapp.security;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

public final class TodoUser extends User {

    private final long id;
    private final LocalDateTime updatedAt;

    public TodoUser(long id, String username, String password, String role, boolean enabled, LocalDateTime updatedAt) {
        super(username, password, enabled, true, true, true, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        this.id = id;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public static long currentId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof TodoUser user)) {
            throw new AccessDeniedException("ログインが必要です");
        }
        return user.getId();
    }
}
