package com.example.todoapp;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import com.example.todoapp.security.TodoUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CountdownService {
    private final TodoMapper mapper;
    public CountdownService(TodoMapper mapper) { this.mapper = mapper; }

    @Transactional(readOnly = true)
    @PreAuthorize("#userId == principal.id")
    public List<CountdownDto> pending(long userId) {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Tokyo"));
        return mapper.findPendingDeadlines(userId).stream().map(todo -> CountdownDto.from(todo, now)).toList();
    }
}
