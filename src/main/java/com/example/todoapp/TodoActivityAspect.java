package com.example.todoapp;

import com.example.todoapp.security.TodoUser;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class TodoActivityAspect {
    private final ActivityRecorder recorder;
    private final TodoMapper todos;
    public TodoActivityAspect(ActivityRecorder recorder, TodoMapper todos) {
        this.recorder = recorder;
        this.todos = todos;
    }

    @AfterReturning("execution(* com.example.todoapp.TodoService.create(..))")
    public void created(JoinPoint point) {
        Todo todo = (Todo) point.getArgs()[1];
        recorder.record((Long) point.getArgs()[0], todo.getId(), "CREATE", todo.getTitle());
    }

    @AfterReturning("execution(* com.example.todoapp.TodoService.update(..))")
    public void updated(JoinPoint point) {
        Long id = (Long) point.getArgs()[0];
        Todo todo = (Todo) point.getArgs()[1];
        recorder.record(TodoUser.currentId(), id, Boolean.TRUE.equals(todo.getCompleted()) ? "COMPLETE" : "UPDATE", todo.getTitle());
    }

    @AfterReturning("execution(* com.example.todoapp.TodoService.delete(..))")
    public void deleted(JoinPoint point) {
        Long id = (Long) point.getArgs()[0];
        long userId = TodoUser.currentId();
        recorder.record(userId, id, "DELETE", todos.findTitleAnyState(id, userId));
    }
}
