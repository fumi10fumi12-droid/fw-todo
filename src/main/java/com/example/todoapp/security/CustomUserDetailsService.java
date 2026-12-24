package com.example.todoapp.security;

import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbcTemplate;

    public CustomUserDetailsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return jdbcTemplate.query(
                "SELECT id, username, password, role, enabled, updated_at FROM users WHERE username = ?",
                (row, rowNumber) -> new TodoUser(row.getLong("id"), row.getString("username"),
                        row.getString("password"), row.getString("role"), row.getBoolean("enabled"),
                        row.getObject("updated_at", LocalDateTime.class)), username)
                .stream()
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("ユーザーが見つかりません"));
    }
}
