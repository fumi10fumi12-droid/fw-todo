package com.example.todoapp;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TodoAuditService {

    private final TodoChangeMapper changes;

    public TodoAuditService(TodoChangeMapper changes) {
        this.changes = changes;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(long userId, Long todoId, String operation, String outcome) {
        changes.insertAudit(userId, todoId, operation, outcome);
    }
}
