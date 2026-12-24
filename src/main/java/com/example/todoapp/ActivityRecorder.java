package com.example.todoapp;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityRecorder {
    private final ActivityMapper mapper;
    public ActivityRecorder(ActivityMapper mapper) { this.mapper = mapper; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(long userId, Long todoId, String action, String title) {
        if (todoId == null || title == null || title.isBlank()) return;
        Activity activity = new Activity();
        activity.setUserId(userId);
        activity.setTargetType("TODO");
        activity.setTargetId(todoId);
        activity.setTargetTitle(title);
        activity.setActionType(action);
        activity.setDescription(action.toLowerCase() + " task");
        mapper.insert(activity);
    }
}
