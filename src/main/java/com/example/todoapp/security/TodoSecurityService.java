package com.example.todoapp.security;

import com.example.todoapp.TodoMapper;
import org.springframework.stereotype.Service;

@Service
public class TodoSecurityService {

    private final TodoMapper todoMapper;

    public TodoSecurityService(TodoMapper todoMapper) {
        this.todoMapper = todoMapper;
    }

    public boolean isOwner(Long id, Object principal) {
        return principal instanceof TodoUser user && Long.valueOf(user.getId()).equals(todoMapper.findOwnerId(id));
    }

    public boolean isMissing(Long id) {
        return todoMapper.findOwnerId(id) == null;
    }
}
