package com.example.todoapp.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(-1)
public class UserManagementMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public UserManagementMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!hasColumn("enabled")) {
            jdbc.execute("ALTER TABLE users ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE");
        }
        if (!hasColumn("updated_at")) {
            jdbc.execute("""
                    ALTER TABLE users ADD COLUMN updated_at DATETIME(6) NOT NULL
                    DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
                    """);
        }
    }

    private boolean hasColumn(String name) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = ?
                )
                """, Boolean.class, name));
    }
}
