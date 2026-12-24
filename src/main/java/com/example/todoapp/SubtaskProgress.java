package com.example.todoapp;

import java.util.List;

public record SubtaskProgress(long total, long completed) {

    public static SubtaskProgress from(List<Todo> subtasks) {
        long completed = subtasks.stream().filter(todo -> Boolean.TRUE.equals(todo.getCompleted())).count();
        return new SubtaskProgress(subtasks.size(), completed);
    }

    public boolean allCompleted() {
        return total > 0 && total == completed;
    }

    public int percentage() {
        return total == 0 ? 0 : (int) (100L * completed / total);
    }
}
