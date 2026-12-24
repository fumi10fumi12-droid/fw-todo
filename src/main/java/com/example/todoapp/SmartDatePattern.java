package com.example.todoapp;

import java.util.regex.Pattern;

public enum SmartDatePattern {
    ISO(Pattern.compile("\\d{4}-\\d{2}-\\d{2}")),
    RELATIVE_DAYS(Pattern.compile("\\d+日後")),
    NEXT_WEEKDAY(Pattern.compile("来週(月|火|水|木|金|土|日)(曜)?(日)?")),
    MONTH_DAY(Pattern.compile("\\d{1,2}月\\d{1,2}日")),
    SLASH_MONTH_DAY(Pattern.compile("\\d{1,2}/\\d{1,2}")),
    TODAY(Pattern.compile("今日")),
    TOMORROW(Pattern.compile("明日"));

    private final Pattern pattern;

    SmartDatePattern(Pattern pattern) { this.pattern = pattern; }
    public boolean matches(String input) { return pattern.matcher(input).matches(); }
}
