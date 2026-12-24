package com.example.todoapp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

import com.example.todoapp.error.TodoNotFoundException;
import com.example.todoapp.security.TodoUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Slf4j
public class TodoService {

    private final TodoMapper todoMapper;
    private final TodoChangeMapper changes;
    private final TodoAuditService audit;

    public TodoService(TodoMapper todoMapper, TodoChangeMapper changes, TodoAuditService audit) {
        this.todoMapper = todoMapper;
        this.changes = changes;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("#userId == principal.id")
    public List<Todo> search(long userId, String keyword, String category, String order, LocalDate from, LocalDate to) {
        return todoMapper.search(userId, keyword, category, order, null, null, from, to, true, false, null, null);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("#userId == principal.id")
    public List<Todo> searchForCsv(long userId, String keyword, String category, String order, String sort, String direction,
            boolean showCompleted, boolean trash) {
        return todoMapper.search(userId, keyword, category, order, sort, direction, null, null, showCompleted, trash, null, null);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("#userId == principal.id")
    public Page<Todo> searchPage(long userId, String keyword, String category, String order, String sort, String direction,
            boolean showCompleted, boolean trash, Pageable requestedPage) {
        int total = todoMapper.countSearch(userId, keyword, category, null, null, showCompleted, trash);
        int size = requestedPage.getPageSize();
        int lastPageIndex = Math.max(0, Math.ceilDiv(total, size) - 1);
        Pageable page = PageRequest.of(Math.min(requestedPage.getPageNumber(), lastPageIndex), size);
        List<Todo> todos = total == 0 ? List.of()
                : todoMapper.search(userId, keyword, category, order, sort, direction, null, null,
                        showCompleted, trash, size, Math.toIntExact(page.getOffset()));
        return new PageImpl<>(todos, page, total);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated() and (@todoSecurityService.isOwner(#id, principal) or @todoSecurityService.isMissing(#id))")
    public Todo findById(Long id) {
        return todoMapper.findById(id, TodoUser.currentId());
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("#userId == principal.id")
    public void create(long userId, Todo todo) {
        todo.setId(null);
        todo.setParentId(null);
        auditCompletion(userId, "CREATE", todo::getId);
        todo.setUserId(userId);
        todo.setCompletedAt(null);
        todo.setDeletedAt(null);
        todo.setPinned(false);
        todoMapper.insert(todo);
        changes.insertHistory(userId, todo.getId(), "CREATE");
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public Long duplicate(Long id, boolean includeSubtasks) {
        long userId = TodoUser.currentId();
        Todo source = todoMapper.findWithSubtasks(id, userId);
        if (source == null) {
            throw new TodoNotFoundException();
        }
        Todo copy = new Todo();
        copy.setUserId(userId);
        copy.setTitle(source.getTitle() + "（コピー）");
        copy.setDetail(source.getDetail());
        copy.setCategory(source.getCategory());
        copy.setPriority(source.getPriority());
        copy.setDueDate(source.getDueDate());
        copy.setCompleted(false);
        copy.setParentId(null);
        todoMapper.insert(copy);
        changes.insertHistory(userId, copy.getId(), "DUPLICATE");
        if (includeSubtasks) {
            for (Todo sourceChild : source.getSubtasks()) {
                Todo child = new Todo();
                child.setUserId(userId);
                child.setParentId(copy.getId());
                child.setTitle(sourceChild.getTitle() + "（コピー）");
                child.setDetail(sourceChild.getDetail());
                child.setCategory(sourceChild.getCategory());
                child.setPriority(sourceChild.getPriority());
                child.setDueDate(sourceChild.getDueDate());
                child.setCompleted(false);
                todoMapper.insert(child);
                changes.insertHistory(userId, child.getId(), "DUPLICATE");
            }
        }
        return copy.getId();
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = TodoNotFoundException.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public void update(Long id, Todo todo) {
        long userId = TodoUser.currentId();
        auditCompletion(userId, "UPDATE", () -> id);
        Todo existing = requireActiveTodo(id, userId);
        todo.setId(id);
        todo.setUserId(userId);
        SubtaskProgress progress = todoMapper.countSubtasks(id, userId);
        if (progress != null) {
            todo.setCompleted(progress.allCompleted());
        }
        boolean wasCompleted = Boolean.TRUE.equals(existing.getCompleted());
        boolean isCompleted = Boolean.TRUE.equals(todo.getCompleted());
        if (!wasCompleted && isCompleted) {
            todo.setCompletedAt(LocalDateTime.now());
        } else if (wasCompleted && !isCompleted) {
            todo.setCompletedAt(null);
        } else {
            todo.setCompletedAt(existing.getCompletedAt());
        }
        todoMapper.update(todo);
        changes.insertHistory(userId, id, "UPDATE");
    }

    @Transactional(rollbackFor = Exception.class, noRollbackFor = TodoNotFoundException.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public void delete(Long id) {
        long userId = TodoUser.currentId();
        auditCompletion(userId, "DELETE", () -> id);
        requireActiveTodo(id, userId);
        todoMapper.softDeleteById(id, userId);
        changes.insertHistory(userId, id, "DELETE");
    }

    @Transactional(rollbackFor = Exception.class)
    public int bulkDelete(List<Long> ids) {
        long userId = TodoUser.currentId();
        if (ids == null) {
            return 0;
        }
        List<Long> selectedIds = ids.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();
        if (selectedIds.isEmpty()) {
            return 0;
        }
        auditCompletion(userId, "BULK_DELETE", () -> null);
        if (todoMapper.hasOtherOwners(userId, selectedIds)) {
            throw new AccessDeniedException("他のユーザーのToDoは削除できません");
        }
        List<Long> activeIds = todoMapper.lockActiveIds(userId, selectedIds);
        if (activeIds.isEmpty()) {
            return 0;
        }
        int count = todoMapper.softDeleteByIds(userId, activeIds);
        for (Long id : activeIds) {
            changes.insertHistory(userId, id, "BULK_DELETE");
        }
        return count;
    }

    @Transactional(rollbackFor = Exception.class)
    public int bulkUpdateCompletion(List<Long> ids, boolean completed) {
        long userId = TodoUser.currentId();
        if (ids == null) return 0;
        List<Long> selected = ids.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (selected.isEmpty()) return 0;
        if (todoMapper.hasOtherOwners(userId, selected)) {
            throw new AccessDeniedException("他のユーザーのToDoは変更できません");
        }
        List<Long> activeIds = todoMapper.lockActiveIds(userId, selected);
        if (activeIds.isEmpty()) return 0;
        int changed = todoMapper.updateCompletionByIds(userId, activeIds, completed,
                completed ? LocalDateTime.now() : null);
        String action = completed ? "BULK_COMPLETE" : "BULK_REOPEN";
        for (Long id : activeIds) changes.insertHistory(userId, id, action);
        auditCompletion(userId, action, () -> null);
        return changed;
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public int addActualMinutes(Long id, int minutes) {
        if (minutes < 1 || minutes > 1440) throw new IllegalArgumentException("Minutes out of range");
        long userId = TodoUser.currentId();
        int updated = todoMapper.addActualMinutes(id, userId, minutes);
        if (updated == 1) changes.insertHistory(userId, id, "TIME_LOGGED");
        return updated;
    }

    @Transactional(readOnly = true)
    public List<Todo> archivedTodos() { return todoMapper.findArchived(TodoUser.currentId()); }

    @Transactional
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public boolean archive(Long id) { return todoMapper.archiveTodo(id, TodoUser.currentId()) == 1; }

    @Transactional
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public boolean unarchive(Long id) { return todoMapper.unarchiveTodo(id, TodoUser.currentId()) == 1; }

    @Transactional
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public boolean permanentlyDeleteArchived(Long id) {
        return todoMapper.permanentlyDeleteArchived(id, TodoUser.currentId()) == 1;
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public boolean restore(Long id) {
        long userId = TodoUser.currentId();
        auditCompletion(userId, "RESTORE", () -> id);
        Todo todo = todoMapper.lockById(id, userId);
        if (todo == null || todo.getDeletedAt() == null) {
            return false;
        }
        todoMapper.restoreById(id, userId);
        changes.insertHistory(userId, id, "RESTORE");
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public boolean togglePinned(Long id) {
        long userId = TodoUser.currentId();
        auditCompletion(userId, "TOGGLE_PIN", () -> id);
        Todo todo = todoMapper.lockById(id, userId);
        if (todo == null || todo.getDeletedAt() != null) {
            return false;
        }
        todoMapper.updatePinned(id, userId, !Boolean.TRUE.equals(todo.getPinned()));
        changes.insertHistory(userId, id, "TOGGLE_PIN");
        return true;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated() and (@todoSecurityService.isOwner(#parentId, principal) or @todoSecurityService.isMissing(#parentId))")
    public Todo findWithSubtasks(Long parentId) {
        Todo parent = todoMapper.findWithSubtasks(parentId, TodoUser.currentId());
        if (parent == null) {
            throw new TodoNotFoundException();
        }
        return parent;
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("isAuthenticated() and (@todoSecurityService.isOwner(#parentId, principal) or @todoSecurityService.isMissing(#parentId))")
    public void addSubtask(Long parentId, String title) {
        long userId = TodoUser.currentId();
        Todo parent = requireActiveTodo(parentId, userId);
        Todo subtask = new Todo();
        subtask.setUserId(userId);
        subtask.setParentId(parentId);
        subtask.setTitle(title.strip());
        subtask.setCategory(parent.getCategory());
        subtask.setPriority(parent.getPriority());
        subtask.setCompleted(false);

        auditCompletion(userId, "SUBTASK_CREATE", subtask::getId);
        todoMapper.insert(subtask);
        changes.insertHistory(userId, subtask.getId(), "SUBTASK_CREATE");
        synchronizeParent(parent, userId);
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("isAuthenticated() and (@todoSecurityService.isOwner(#parentId, principal) or @todoSecurityService.isMissing(#parentId))")
    public void toggleSubtask(Long parentId, Long subtaskId) {
        long userId = TodoUser.currentId();
        Todo parent = requireActiveTodo(parentId, userId);
        Todo subtask = requireSubtask(subtaskId, parentId, userId);
        boolean done = !Boolean.TRUE.equals(subtask.getCompleted());

        auditCompletion(userId, "SUBTASK_TOGGLE", () -> subtaskId);
        todoMapper.updateCompletion(subtaskId, userId, done, done ? LocalDateTime.now() : null);
        changes.insertHistory(userId, subtaskId, "SUBTASK_TOGGLE");
        synchronizeParent(parent, userId);
    }

    @Transactional(rollbackFor = Exception.class)
    @PreAuthorize("isAuthenticated() and (@todoSecurityService.isOwner(#parentId, principal) or @todoSecurityService.isMissing(#parentId))")
    public void deleteSubtask(Long parentId, Long subtaskId) {
        long userId = TodoUser.currentId();
        Todo parent = requireActiveTodo(parentId, userId);
        requireSubtask(subtaskId, parentId, userId);

        auditCompletion(userId, "SUBTASK_DELETE", () -> subtaskId);
        todoMapper.softDeleteSubtask(subtaskId, parentId, userId);
        changes.insertHistory(userId, subtaskId, "SUBTASK_DELETE");
        synchronizeParent(parent, userId);
    }

    private void synchronizeParent(Todo parent, long userId) {
        Long parentId = parent.getId();
        SubtaskProgress progress = todoMapper.countSubtasks(parentId, userId);
        if (progress == null || progress.allCompleted() == Boolean.TRUE.equals(parent.getCompleted())) {
            return;
        }
        boolean done = progress.allCompleted();
        todoMapper.updateCompletion(parentId, userId, done, done ? LocalDateTime.now() : null);
        changes.insertHistory(userId, parentId, done ? "AUTO_COMPLETE" : "AUTO_REOPEN");
    }

    private Todo requireSubtask(Long id, Long parentId, long userId) {
        Todo todo = todoMapper.findSubtask(id, parentId, userId);
        if (todo == null) {
            throw new TodoNotFoundException();
        }
        return todo;
    }

    private Todo requireActiveTodo(Long id, long userId) {
        Todo todo = todoMapper.lockById(id, userId);
        if (todo == null || todo.getDeletedAt() != null) {
            throw new TodoNotFoundException();
        }
        return todo;
    }

    private void auditCompletion(long userId, String operation, Supplier<Long> todoId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                String outcome = switch (status) {
                    case STATUS_COMMITTED -> "COMMITTED";
                    case STATUS_ROLLED_BACK -> "ROLLED_BACK";
                    default -> "UNKNOWN";
                };
                Long id = todoId.get();
                try {
                    audit.record(userId, id, operation, outcome);
                    log.info("ToDoの操作を記録しました。operation={} id={} outcome={}", operation, id, outcome);
                } catch (RuntimeException exception) {
                    log.error("ToDoの監査ログを保存できませんでした。operation={} id={} outcome={} error={}",
                            operation, id, outcome, exception.getClass().getSimpleName());
                }
            }
        });
    }
}
