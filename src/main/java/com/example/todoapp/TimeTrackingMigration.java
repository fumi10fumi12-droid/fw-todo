package com.example.todoapp;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class TimeTrackingMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public TimeTrackingMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfMissing("estimated_minutes", "INT NULL");
        addColumnIfMissing("actual_minutes", "INT NOT NULL DEFAULT 0");
    }

    private void addColumnIfMissing(String name, String definition) {
        Boolean exists = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' AND COLUMN_NAME = ?)
                """, Boolean.class, name);
        if (!Boolean.TRUE.equals(exists)) jdbc.execute("ALTER TABLE todos ADD COLUMN " + name + " " + definition);
    }
}
