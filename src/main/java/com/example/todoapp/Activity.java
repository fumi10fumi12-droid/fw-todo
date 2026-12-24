package com.example.todoapp;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Activity {
    private Long id;
    private Long userId;
    private String actionType;
    private String targetType;
    private Long targetId;
    private String targetTitle;
    private String description;
    private LocalDateTime createdAt;
}
