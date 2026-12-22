package com.example.todoapp.api;

import java.util.List;

import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import org.springframework.web.bind.annotation.GetMapping;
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
}
