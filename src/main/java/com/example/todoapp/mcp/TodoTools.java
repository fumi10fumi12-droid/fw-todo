package com.example.todoapp.mcp;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.example.todoapp.Priority;
import com.example.todoapp.Todo;
import com.example.todoapp.TodoService;
import com.example.todoapp.api.HolidayClient;
import com.example.todoapp.api.TodoDto;
import com.example.todoapp.security.TodoUser;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TodoTools {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "デザイン", "マーケティング", "プログラミング", "資格", "就職活動");

    private final TodoService todoService;
    private final HolidayClient holidayClient;

    public TodoTools(TodoService todoService, HolidayClient holidayClient) {
        this.todoService = todoService;
        this.holidayClient = holidayClient;
    }

    @McpTool(name = "list_todos", description = "一覧を返す（期間・ジャンルで絞れる）")
    public List<TodoDto> listTodos(
            @McpToolParam(description = "やることのキーワード", required = false) String keyword,
            @McpToolParam(description = "ジャンル", required = false) String category,
            @McpToolParam(description = "期限の開始日（yyyy-MM-dd）", required = false) String from,
            @McpToolParam(description = "期限の終了日（yyyy-MM-dd）", required = false) String to) {
        LocalDate fromDate = from == null ? null : LocalDate.parse(from);
        LocalDate toDate = to == null ? null : LocalDate.parse(to);

        return todoService.search(TodoUser.currentId(), keyword, category, "asc", fromDate, toDate).stream()
                .map(TodoDto::from)
                .toList();
    }

    @McpTool(name = "get_todo", description = "やることを1件返す")
    public TodoDto getTodo(
            @McpToolParam(description = "やることのID", required = true) Long id) {
        Todo todo = todoService.findById(id);
        return todo == null ? null : TodoDto.from(todo);
    }

    @McpTool(name = "add_todo", description = "やることを1件足す")
    public TodoDto addTodo(
            @McpToolParam(description = "やること", required = true) String title,
            @McpToolParam(description = "メモ", required = false) String detail,
            @McpToolParam(description = "ジャンル", required = true) String category,
            @McpToolParam(description = "優先度", required = true) Integer priority,
            @McpToolParam(description = "期限（yyyy-MM-dd）", required = false) String dueDate) {
        validateCategory(category);

        Todo todo = new Todo();
        todo.setTitle(title);
        todo.setDetail(detail);
        todo.setCategory(category);
        todo.setPriority(requirePriority(priority));
        todo.setDueDate(dueDate == null || dueDate.isBlank() ? null : LocalDate.parse(dueDate));
        todo.setCompleted(false);
        todoService.create(TodoUser.currentId(), todo);
        return TodoDto.from(todoService.findById(todo.getId()));
    }

    @McpTool(name = "update_todo", description = "やることを1件直す（期限を変えるのもこれ）")
    public TodoDto updateTodo(
            @McpToolParam(description = "やることのID", required = true) Long id,
            @McpToolParam(description = "やること", required = false) String title,
            @McpToolParam(description = "メモ", required = false) String detail,
            @McpToolParam(description = "ジャンル", required = false) String category,
            @McpToolParam(description = "優先度", required = false) Integer priority,
            @McpToolParam(description = "期限（yyyy-MM-dd、空文字で期限を削除）", required = false) String dueDate) {
        if (category != null) {
            validateCategory(category);
        }

        Todo todo = todoService.findById(id);
        if (todo == null) {
            return null;
        }
        if (title != null) {
            todo.setTitle(title);
        }
        if (detail != null) {
            todo.setDetail(detail);
        }
        if (category != null) {
            todo.setCategory(category);
        }
        if (priority != null) {
            todo.setPriority(requirePriority(priority));
        }
        if (dueDate != null) {
            todo.setDueDate(dueDate.isBlank() ? null : LocalDate.parse(dueDate));
        }
        todoService.update(id, todo);
        return TodoDto.from(todoService.findById(id));
    }

    @McpTool(name = "complete_todo", description = "やることを完了にする")
    public TodoDto completeTodo(
            @McpToolParam(description = "やることのID", required = true) Long id) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            return null;
        }
        todo.setCompleted(true);
        todoService.update(id, todo);
        return TodoDto.from(todoService.findById(id));
    }

    @McpTool(name = "delete_todo", description = "やることを1件消す")
    public boolean deleteTodo(
            @McpToolParam(description = "やることのID", required = true) Long id) {
        if (todoService.findById(id) == null) {
            return false;
        }
        todoService.delete(id);
        return true;
    }

    @McpTool(name = "find_free_days", description = "期間の中で、期限のやることが無く、土日でも祝日でもない「空いている日」を返す。やることの期限を動かす先を決めるのに使う")
    public List<LocalDate> findFreeDays(
            @McpToolParam(description = "開始日（yyyy-MM-dd）", required = true) String from,
            @McpToolParam(description = "終了日（yyyy-MM-dd）", required = true) String to) {
        LocalDate startDate = LocalDate.parse(from);
        LocalDate endDate = LocalDate.parse(to);
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("開始日は終了日以前にしてください");
        }

        Set<LocalDate> dueDates = new HashSet<>();
        todoService.search(TodoUser.currentId(), null, null, "asc", startDate, endDate).stream()
                .map(Todo::getDueDate)
                .filter(dueDate -> dueDate != null)
                .forEach(dueDates::add);

        HolidayClient.HolidayResult holidayResult = holidayClient.fetchHolidays();
        if (holidayResult.unavailable()) {
            throw new IllegalStateException("祝日一覧を取得できないため、空いている日を判定できません");
        }
        Set<String> holidays = holidayResult.holidays().keySet();

        List<LocalDate> freeDays = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            if (!dueDates.contains(date)
                    && dayOfWeek != DayOfWeek.SATURDAY
                    && dayOfWeek != DayOfWeek.SUNDAY
                    && !holidays.contains(date.toString())) {
                freeDays.add(date);
            }
        }
        return freeDays;
    }

    @McpTool(name = "summarize_week",
            description = "指定した期限の範囲に入るやることを数え、合計件数・ジャンル別の件数・期限切れの未完了件数を返す。開始日・終了日を省くと、その側の期限を絞らない")
    public WeekSummary summarizeWeek(
            @McpToolParam(description = "期限の開始日（yyyy-MM-dd、この日を含む）", required = false) String from,
            @McpToolParam(description = "期限の終了日（yyyy-MM-dd、この日を含む）", required = false) String to) {
        LocalDate fromDate = from == null ? null : LocalDate.parse(from);
        LocalDate toDate = to == null ? null : LocalDate.parse(to);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("開始日は終了日以前にしてください");
        }

        List<Todo> todos = todoService.search(TodoUser.currentId(), null, null, "asc", fromDate, toDate);
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));
        Map<String, Integer> byCategory = new TreeMap<>();
        int overdueCount = 0;
        for (Todo todo : todos) {
            byCategory.merge(todo.getCategory(), 1, Integer::sum);
            LocalDate dueDate = todo.getDueDate();
            if (dueDate != null && dueDate.isBefore(today) && !Boolean.TRUE.equals(todo.getCompleted())) {
                overdueCount++;
            }
        }
        return new WeekSummary(todos.size(), byCategory, overdueCount);
    }

    public record WeekSummary(int totalCount, Map<String, Integer> byCategory, int overdueCount) {
    }

    private static Priority requirePriority(int code) {
        Priority priority = Priority.fromCode(code);
        if (priority == null) {
            throw new IllegalArgumentException("優先度は1（高）、2（中）、3（低）から選んでください");
        }
        return priority;
    }

    private void validateCategory(String category) {
        if (!ALLOWED_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("ジャンルは指定された5種類から選んでください");
        }
    }
}
