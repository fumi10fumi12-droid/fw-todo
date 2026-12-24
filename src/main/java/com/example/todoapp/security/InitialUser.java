package com.example.todoapp.security;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class InitialUser implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String passwordFile;
    private final String bootstrapAdmin;

    public InitialUser(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder,
            @Value("${todo.auth.initial-username:}") String username,
            @Value("${todo.auth.initial-password-file:}") String passwordFile,
            @Value("${todo.auth.bootstrap-admin-username:}") String bootstrapAdmin) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.passwordFile = passwordFile;
        this.bootstrapAdmin = bootstrapAdmin;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        createInitialUser();
        if (!bootstrapAdmin.isBlank() && !Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'ADMIN' AND enabled = TRUE)", Boolean.class))) {
            int updated = jdbcTemplate.update(
                    "UPDATE users SET role = 'ADMIN' WHERE username = ? AND enabled = TRUE", bootstrapAdmin);
            if (updated == 0) {
                throw new IllegalStateException("指定した初期管理者が見つからないか、無効になっています");
            }
        }
    }

    private void createInitialUser() throws Exception {
        if (username.isBlank() && passwordFile.isBlank()) {
            return;
        }
        if (username.isBlank() || username.length() > 100 || passwordFile.isBlank()) {
            throw new IllegalArgumentException("初期ユーザー名とパスワードファイルを指定してください");
        }
        if (Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM users WHERE username = ?)", Boolean.class, username))) {
            return;
        }

        String password = Files.readString(Path.of(passwordFile)).stripTrailing();
        if (password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("初期パスワードは空にせず、UTF-8で72バイト以内にしてください");
        }
        try {
            jdbcTemplate.update("INSERT INTO users (username, password, role) VALUES (?, ?, 'USER')",
                    username, passwordEncoder.encode(password));
        } catch (DuplicateKeyException ignored) {
            // A concurrent startup already created this username.
        }
    }
}
