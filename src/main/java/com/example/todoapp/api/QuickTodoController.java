package com.example.todoapp.api;

import java.net.URI;

import com.example.todoapp.Priority;
import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import com.example.todoapp.UiMessages;
import com.example.todoapp.security.TodoUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuickTodoController {

    private final TodoService todoService;
    private final UiMessages messages;

    public QuickTodoController(TodoService todoService, UiMessages messages) {
        this.todoService = todoService;
        this.messages = messages;
    }

    @PostMapping("/api/todo")
    public ResponseEntity<?> create(@Valid @RequestBody QuickTodoRequest request, BindingResult errors,
            @AuthenticationPrincipal TodoUser user) {
        if (errors.hasErrors()) {
            String message = errors.getFieldErrors().getFirst().getCode().equals("Size")
                    ? messages.get("validation.todo.title.size") : messages.get("validation.todo.title.required");
            return ResponseEntity.badRequest().body(java.util.Map.of("message", message));
        }
        Todo todo = new Todo();
        todo.setTitle(request.title().strip());
        todo.setCategory("その他");
        todo.setPriority(Priority.LOW);
        todo.setCompleted(false);
        todoService.create(user.getId(), todo);
        TodoDto created = TodoDto.from(todoService.findById(todo.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).location(URI.create("/api/todos/" + created.getId())).body(created);
    }
}
