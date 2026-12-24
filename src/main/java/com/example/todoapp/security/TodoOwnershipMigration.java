package com.example.todoapp.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class TodoOwnershipMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final String legacyOwner;

    public TodoOwnershipMigration(JdbcTemplate jdbc,
            @Value("${todo.auth.legacy-owner-username:}") String legacyOwner) {
        this.jdbc = jdbc;
        this.legacyOwner = legacyOwner;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> nullable = jdbc.queryForList("""
                SELECT IS_NULLABLE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' AND COLUMN_NAME = 'user_id'
                """, String.class);
        if (nullable.isEmpty()) {
            jdbc.execute("ALTER TABLE todos ADD COLUMN user_id BIGINT NULL");
        }
        if (nullable.isEmpty() || "YES".equals(nullable.getFirst())) {
            if (Boolean.TRUE.equals(jdbc.queryForObject(
                    "SELECT EXISTS (SELECT 1 FROM todos WHERE user_id IS NULL)", Boolean.class))) {
                jdbc.update("UPDATE todos SET user_id = ?, updated_at = updated_at WHERE user_id IS NULL", legacyOwnerId());
            }
            jdbc.execute("ALTER TABLE todos MODIFY COLUMN user_id BIGINT NOT NULL");
        }
        Boolean foreignKeyExists = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.KEY_COLUMN_USAGE
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' AND COLUMN_NAME = 'user_id'
                      AND REFERENCED_TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME = 'users'
                      AND REFERENCED_COLUMN_NAME = 'id'
                )
                """, Boolean.class);
        if (!Boolean.TRUE.equals(foreignKeyExists)) {
            jdbc.execute("ALTER TABLE todos ADD CONSTRAINT fk_todos_user FOREIGN KEY (user_id) REFERENCES users(id)");
        }
    }

    private long legacyOwnerId() {
        List<Long> users = legacyOwner.isBlank()
                ? jdbc.queryForList("SELECT id FROM users ORDER BY id LIMIT 2", Long.class)
                : jdbc.queryForList("SELECT id FROM users WHERE username = ?", Long.class, legacyOwner);
        if (users.size() != 1) {
            throw new IllegalStateException(
                    "既存のToDoの引き継ぎ先を todo.auth.legacy-owner-username に指定してください");
        }
        return users.getFirst();
    }
}
