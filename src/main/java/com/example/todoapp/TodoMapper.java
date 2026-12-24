package com.example.todoapp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TodoMapper {
    List<Todo> search(@Param("userId") long userId, @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("order") String order, @Param("sort") String sort, @Param("direction") String direction,
            @Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("showCompleted") boolean showCompleted, @Param("trash") boolean trash,
            @Param("limit") Integer limit,
            @Param("offset") Integer offset);

    int countSearch(@Param("userId") long userId, @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("from") LocalDate from, @Param("to") LocalDate to,
            @Param("showCompleted") boolean showCompleted, @Param("trash") boolean trash);

    void insert(Todo todo);

    Long findOwnerId(@Param("id") Long id);

    Todo findById(@Param("id") Long id, @Param("userId") long userId);

    Todo findWithSubtasks(@Param("id") Long id, @Param("userId") long userId);

    Todo findSubtask(@Param("id") Long id, @Param("parentId") Long parentId, @Param("userId") long userId);

    SubtaskProgress countSubtasks(@Param("parentId") Long parentId, @Param("userId") long userId);

    void updateCompletion(@Param("id") Long id, @Param("userId") long userId,
            @Param("completed") boolean completed, @Param("completedAt") LocalDateTime completedAt);

    void softDeleteSubtask(@Param("id") Long id, @Param("parentId") Long parentId, @Param("userId") long userId);

    Todo lockById(@Param("id") Long id, @Param("userId") long userId);

    void update(Todo todo);

    void updatePinned(@Param("id") Long id, @Param("userId") long userId, @Param("pinned") boolean pinned);

    void softDeleteById(@Param("id") Long id, @Param("userId") long userId);

    boolean hasOtherOwners(@Param("userId") long userId, @Param("ids") List<Long> ids);

    List<Long> lockActiveIds(@Param("userId") long userId, @Param("ids") List<Long> ids);

    int softDeleteByIds(@Param("userId") long userId, @Param("ids") List<Long> ids);

    int updateCompletionByIds(@Param("userId") long userId, @Param("ids") List<Long> ids,
            @Param("completed") boolean completed, @Param("completedAt") java.time.LocalDateTime completedAt);

    int addActualMinutes(@Param("id") Long id, @Param("userId") long userId, @Param("minutes") int minutes);

    int archiveTodo(@Param("id") Long id, @Param("userId") long userId);
    int unarchiveTodo(@Param("id") Long id, @Param("userId") long userId);
    List<Todo> findArchived(@Param("userId") long userId);
    int autoArchive(@Param("days") int days);
    int permanentlyDeleteArchived(@Param("id") Long id, @Param("userId") long userId);

    Map<String, Object> dashboardCounts(@Param("userId") long userId);
    List<Map<String, Object>> dashboardStatuses(@Param("userId") long userId);
    List<Map<String, Object>> dashboardCategories(@Param("userId") long userId);
    List<Map<String, Object>> dashboardCompletions(@Param("userId") long userId);
    List<Map<String, Object>> dashboardYearCompletions(@Param("userId") long userId);
    String findTitleAnyState(@Param("id") Long id, @Param("userId") long userId);
    List<Todo> findPendingDeadlines(@Param("userId") long userId);

    void restoreById(@Param("id") Long id, @Param("userId") long userId);
}
