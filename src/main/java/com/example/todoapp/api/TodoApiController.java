package com.example.todoapp.api;

import java.net.URI;
import java.util.Map;
import java.util.List;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    public TodoApiController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping
    public List<TodoDto> getTodos(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "order", defaultValue = "asc") String order) {
        List<Todo> todos = todoService.search(keyword, category, order);
        return todos.stream()
                .map(todo -> TodoDto.from(todoService.findById(todo.getId())))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTodo(@PathVariable("id") Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            return notFound("/api/todos/" + id);
        }
        return ResponseEntity.ok(TodoDto.from(todo));
    }

    @PostMapping
    public ResponseEntity<TodoDto> createTodo(@RequestBody Todo todo) {
        if (todo.getCompleted() == null) {
            todo.setCompleted(false);
        }
        todoService.create(todo);
        Todo created = todoService.findById(todo.getId());
        URI location = URI.create("/api/todos/" + created.getId());
        return ResponseEntity.created(location).body(TodoDto.from(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateTodo(@PathVariable("id") Long id, @RequestBody Todo todo) {
        Todo existing = todoService.findById(id);
        if (existing == null) {
            return notFound("/api/todos/" + id);
        }
        todo.setId(id);
        todoService.update(todo);
        Todo updated = todoService.findById(id);
        return ResponseEntity.ok(TodoDto.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTodo(@PathVariable("id") Long id) {
        Todo existing = todoService.findById(id);
        if (existing == null) {
            return notFound("/api/todos/" + id);
        }
        todoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Map<String, Object>> notFound(String instance) {
        Map<String, Object> body = Map.of(
                "type", "about:blank",
                "title", "Not Found",
                "status", HttpStatus.NOT_FOUND.value(),
                "detail", "指定したToDoは見つかりませんでした",
                "instance", instance);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }
}
