package com.example.todoapp;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class SubtaskSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public SubtaskSchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        Boolean columnExists = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'todos' AND COLUMN_NAME = 'parent_id'
                )
                """, Boolean.class);
        if (!Boolean.TRUE.equals(columnExists)) {
            jdbc.execute("""
                    ALTER TABLE todos
                        ADD COLUMN parent_id BIGINT NULL,
                        ADD CONSTRAINT fk_todos_parent FOREIGN KEY (parent_id)
                            REFERENCES todos(id) ON DELETE CASCADE
                    """);
            return;
        }
        Boolean keyExists = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.REFERENTIAL_CONSTRAINTS
                    WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'todos'
                      AND CONSTRAINT_NAME = 'fk_todos_parent'
                )
                """, Boolean.class);
        if (!Boolean.TRUE.equals(keyExists)) {
            jdbc.execute("""
                    ALTER TABLE todos ADD CONSTRAINT fk_todos_parent
                        FOREIGN KEY (parent_id) REFERENCES todos(id) ON DELETE CASCADE
                    """);
        }
    }
}
