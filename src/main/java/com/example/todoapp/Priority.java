package com.example.todoapp;

public enum Priority {
    HIGH(1, "高", "priority-high"),
    MEDIUM(2, "中", "priority-medium"),
    LOW(3, "低", "priority-low");

    private final int code;
    private final String displayName;
    private final String cssClass;

    Priority(int code, String displayName, String cssClass) {
        this.code = code;
        this.displayName = displayName;
        this.cssClass = cssClass;
    }

    public int getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCssClass() {
        return cssClass;
    }

    public boolean isHigh() {
        return this == HIGH;
    }

    public static Priority fromCode(int code) {
        for (Priority priority : values()) {
            if (priority.code == code) {
                return priority;
            }
        }
        return null;
    }
}
