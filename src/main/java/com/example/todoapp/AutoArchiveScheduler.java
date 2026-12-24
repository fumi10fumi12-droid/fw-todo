package com.example.todoapp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AutoArchiveScheduler {
    private final TodoMapper todos;
    @Value("${todo.archive.days:30}") private int archiveDays;
    public AutoArchiveScheduler(TodoMapper todos) { this.todos = todos; }

    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Tokyo")
    @Transactional
    public void archiveOldCompletedTodos() {
        todos.autoArchive(Math.max(1, archiveDays));
    }
}
