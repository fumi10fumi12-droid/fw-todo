package com.example.todoapp.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.todoapp.Priority;
import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import com.example.todoapp.UiMessages;
import com.example.todoapp.error.TodoNotFoundException;
import com.example.todoapp.security.TodoUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/todos")
public class TodoApiController {

    private final TodoService todoService;
    private final UiMessages messages;

    public TodoApiController(TodoService todoService, UiMessages messages) {
        this.todoService = todoService;
        this.messages = messages;
    }

    @GetMapping
    public List<TodoDto> getTodos(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = ISO.DATE) LocalDate to,
            @AuthenticationPrincipal TodoUser user) {
        List<Todo> todos = todoService.search(user.getId(), keyword, category, order, from, to);
        return todos.stream()
                .map(todo -> TodoDto.from(todoService.findById(todo.getId())))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTodo(@PathVariable("id") Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            throw new TodoNotFoundException();
        }
        return ResponseEntity.ok(TodoDto.from(todo));
    }

    @PostMapping("/{id}/time")
    public ResponseEntity<?> addTime(@PathVariable Long id, @RequestBody TimeLogRequest request) {
        int updated = todoService.addActualMinutes(id, request.minutes());
        if (updated == 0) throw new TodoNotFoundException();
        Todo todo = todoService.findById(id);
        return ResponseEntity.ok(TodoDto.from(todo));
    }

    public record TimeLogRequest(int minutes) { }

    @PostMapping
    public ResponseEntity<?> createTodo(
            @Valid @RequestBody TodoRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal TodoUser user,
            HttpServletRequest httpRequest) {
        if (bindingResult.hasErrors()) {
            return badRequest(bindingResult, httpRequest);
        }
        Todo todo = toTodo(request);
        if (todo.getCompleted() == null) {
            todo.setCompleted(false);
        }
        todoService.create(user.getId(), todo);
        Todo created = todoService.findById(todo.getId());
        URI location = URI.create("/api/todos/" + created.getId());
        return ResponseEntity.created(location).body(TodoDto.from(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateTodo(
            @PathVariable("id") Long id,
            @Valid @RequestBody TodoRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest) {
        Todo existing = todoService.findById(id);
        if (existing == null) {
            throw new TodoNotFoundException();
        }
        if (bindingResult.hasErrors()) {
            return badRequest(bindingResult, httpRequest);
        }
        Todo todo = toTodo(request);
        todo.setId(id);
        todoService.update(id, todo);
        Todo updated = todoService.findById(id);
        return ResponseEntity.ok(TodoDto.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTodo(@PathVariable("id") Long id) {
        Todo existing = todoService.findById(id);
        if (existing == null) {
            throw new TodoNotFoundException();
        }
        todoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private Todo toTodo(TodoRequest request) {
        Todo todo = new Todo();
        todo.setTitle(request.getTitle());
        todo.setDetail(request.getDetail());
        todo.setCategory(request.getCategory());
        todo.setPriority(Priority.fromCode(request.getPriority()));
        todo.setDueDate(request.getDueDate());
        todo.setCompleted(request.getCompleted());
        return todo;
    }

    private ResponseEntity<Map<String, Object>> badRequest(
            BindingResult bindingResult, HttpServletRequest request) {
        Map<String, String> messagesByField = new LinkedHashMap<>();
        for (FieldError error : bindingResult.getFieldErrors()) {
            String message = error.getDefaultMessage();
            if ("title".equals(error.getField())
                    && "NotBlank".equals(error.getCode())) {
                messagesByField.put("title", message);
            } else {
                messagesByField.putIfAbsent(error.getField(), message);
            }
        }
        List<Map<String, String>> errors = new ArrayList<>();
        messagesByField.forEach((field, message) -> errors.add(Map.of(
                "field", field,
                "message", message)));
        Map<String, Object> body = Map.of(
                "type", "about:blank",
                "title", "Bad Request",
                "status", HttpStatus.BAD_REQUEST.value(),
                "detail", messages.get("error.badRequest"),
                "instance", request.getRequestURI(),
                "errors", errors);
        return ResponseEntity.badRequest().body(body);
    }
}
