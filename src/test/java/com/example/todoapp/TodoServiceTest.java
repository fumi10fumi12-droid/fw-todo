package com.example.todoapp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.example.todoapp.error.TodoNotFoundException;
import com.example.todoapp.security.TodoUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    private static final long USER = 7L;
    private static final long ID = 10L;

    @Mock
    private TodoMapper todoMapper;

    @Mock
    private TodoChangeMapper changes;

    @Mock
    private TodoAuditService audit;

    @InjectMocks
    private TodoService service;

    @BeforeEach
    void setUp() {
        TodoUser user = new TodoUser(USER, "owner", "unused", "USER", true, null);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("期間検索はユーザーと日付をMapperに渡す")
    void searchesByDate() {
        LocalDate from = LocalDate.of(2026, 12, 20);
        LocalDate to = from.plusDays(6);
        Todo todo = active();
        when(todoMapper.search(USER, "plan", "資格", "asc", null, null, from, to, true, false, null, null))
                .thenReturn(List.of(todo));
        assertThat(service.search(USER, "plan", "資格", "asc", from, to)).containsExactly(todo);
        verify(todoMapper).search(USER, "plan", "資格", "asc", null, null, from, to, true, false, null, null);
    }

    @Test
    @DisplayName("CSV検索は絞り込みと順序を保ち、ページ範囲を指定しない")
    void exportsAllMatchingRows() {
        Todo todo = active();
        when(todoMapper.search(USER, "plan", "", "asc", "priority", "desc", null, null, false, true, null, null))
                .thenReturn(List.of(todo));
        assertThat(service.searchForCsv(USER, "plan", "", "asc", "priority", "desc", false, true))
                .containsExactly(todo);
        verify(todoMapper).search(USER, "plan", "", "asc", "priority", "desc", null, null, false, true, null, null);
    }

    @Test
    @DisplayName("範囲外のページは最後のページに補正する")
    void clampsPageAndReturnsTotal() {
        when(todoMapper.countSearch(USER, "", "", null, null, true, false)).thenReturn(11);
        Todo todo = active();
        when(todoMapper.search(USER, "", "", "asc", "title", "asc", null, null, true, false, 10, 10))
                .thenReturn(List.of(todo));
        Page<Todo> page = service.searchPage(USER, "", "", "asc", "title", "asc", true, false, PageRequest.of(4, 10));
        assertThat(page.getContent()).containsExactly(todo);
        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.getTotalElements()).isEqualTo(11);
    }

    @Test
    @DisplayName("検索が0件なら行の検索SQLを実行しない")
    void skipsRowQueryForEmptyPage() {
        when(todoMapper.countSearch(USER, "none", "", null, null, false, false)).thenReturn(0);
        assertThat(service.searchPage(USER, "none", "", "asc", "dueDate", "asc", false, false, PageRequest.of(0, 10)))
                .isEmpty();
        verify(todoMapper).countSearch(USER, "none", "", null, null, false, false);
        org.mockito.Mockito.verifyNoMoreInteractions(todoMapper);
    }

    @Test
    @DisplayName("取得時はログイン中のユーザーIDを使う")
    void findsByIdForCurrentOwner() {
        Todo todo = active();
        when(todoMapper.findById(ID, USER)).thenReturn(todo);
        assertThat(service.findById(ID)).isSameAs(todo);
        verify(todoMapper).findById(ID, USER);
    }

    @Test
    @DisplayName("作成時に所有者を設定し、採番されたIDで履歴と監査を記録する")
    void createsWithHistoryAndAudit() {
        Todo todo = active();
        todo.setUserId(99L);
        todo.setPinned(true);
        doAnswer(call -> {
            assertThat(todo.getId()).isNull();
            todo.setId(ID);
            return null;
        }).when(todoMapper).insert(todo);
        service.create(USER, todo);
        assertThat(todo.getUserId()).isEqualTo(USER);
        assertThat(todo.getPinned()).isFalse();
        var order = inOrder(todoMapper, changes);
        order.verify(todoMapper).insert(todo);
        order.verify(changes).insertHistory(USER, ID, "CREATE");
        verifyNoInteractions(audit);
        complete(TransactionSynchronization.STATUS_COMMITTED);
        verify(audit).record(USER, ID, "CREATE", "COMMITTED");
    }

    @Test
    @DisplayName("履歴が失敗すると例外を伝え、取り消しの監査を記録する")
    void auditsRollbackAfterHistoryFailure() {
        Todo todo = active();
        doAnswer(call -> { todo.setId(ID); return null; }).when(todoMapper).insert(todo);
        doThrow(new IllegalStateException("history failed")).when(changes).insertHistory(USER, ID, "CREATE");
        assertThatThrownBy(() -> service.create(USER, todo)).isInstanceOf(IllegalStateException.class);
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        verify(audit).record(USER, ID, "CREATE", "ROLLED_BACK");
    }

    @Test
    @DisplayName("完了への更新で完了日時と履歴を設定する")
    void updatesWhenCompleted() {
        Todo updated = active();
        updated.setCompleted(true);
        when(todoMapper.lockById(ID, USER)).thenReturn(active());
        service.update(ID, updated);
        assertThat(updated.getCompletedAt()).isNotNull();
        assertThat(updated.getUserId()).isEqualTo(USER);
        verify(todoMapper).update(updated);
        verify(changes).insertHistory(USER, ID, "UPDATE");
    }

    @Test
    @DisplayName("未完了に戻すと完了日時が消える")
    void clearsCompletionTimeWhenReopened() {
        Todo before = active();
        before.setCompleted(true);
        before.setCompletedAt(LocalDateTime.of(2026, 12, 23, 12, 0));
        Todo updated = active();
        updated.setCompletedAt(before.getCompletedAt());
        when(todoMapper.lockById(ID, USER)).thenReturn(before);
        service.update(ID, updated);
        assertThat(updated.getCompletedAt()).isNull();
    }

    @Test
    @DisplayName("削除時は物理削除せず論理削除し、履歴を保存する")
    void deletesAndRecordsHistory() {
        when(todoMapper.lockById(ID, USER)).thenReturn(active());
        service.delete(ID);
        verify(todoMapper).softDeleteById(ID, USER);
        verify(changes).insertHistory(USER, ID, "DELETE");
    }

    @Test
    @DisplayName("削除する項目がなければ404用の例外になり、履歴を書かない")
    void doesNotDeleteMissingTodo() {
        when(todoMapper.lockById(ID, USER)).thenReturn(null);
        assertThatThrownBy(() -> service.delete(ID)).isInstanceOf(TodoNotFoundException.class);
        verify(todoMapper, never()).softDeleteById(ID, USER);
        verifyNoInteractions(changes);
    }

    @Test
    @DisplayName("一括削除はIDを重複させず、実際に削除する項目ごとに履歴を作る")
    void bulkDeletesUniqueOwnedRows() {
        when(todoMapper.hasOtherOwners(USER, List.of(ID, 20L))).thenReturn(false);
        when(todoMapper.lockActiveIds(USER, List.of(ID, 20L))).thenReturn(List.of(ID));
        when(todoMapper.softDeleteByIds(USER, List.of(ID))).thenReturn(1);
        assertThat(service.bulkDelete(Arrays.asList(ID, null, ID, -1L, 20L))).isEqualTo(1);
        verify(changes).insertHistory(USER, ID, "BULK_DELETE");
    }

    @Test
    @DisplayName("他のユーザーのIDを含む一括削除は途中まで実行しない")
    void rejectsMixedOwnership() {
        when(todoMapper.hasOtherOwners(USER, List.of(ID, 20L))).thenReturn(true);
        assertThatThrownBy(() -> service.bulkDelete(List.of(ID, 20L))).isInstanceOf(AccessDeniedException.class);
        verify(todoMapper, never()).softDeleteByIds(USER, List.of(ID, 20L));
        verifyNoInteractions(changes);
    }

    @Test
    @DisplayName("削除済みの項目を復元し、履歴を保存する")
    void restoresDeletedTodo() {
        Todo deleted = active();
        deleted.setDeletedAt(LocalDateTime.of(2026, 12, 23, 12, 0));
        when(todoMapper.lockById(ID, USER)).thenReturn(deleted);
        assertThat(service.restore(ID)).isTrue();
        verify(todoMapper).restoreById(ID, USER);
        verify(changes).insertHistory(USER, ID, "RESTORE");
    }

    @Test
    @DisplayName("印を切り替えて履歴を保存する")
    void togglesPin() {
        Todo pinned = active();
        pinned.setPinned(true);
        when(todoMapper.lockById(ID, USER)).thenReturn(pinned);
        assertThat(service.togglePinned(ID)).isTrue();
        verify(todoMapper).updatePinned(ID, USER, false);
        verify(changes).insertHistory(USER, ID, "TOGGLE_PIN");
    }

    private static Todo active() {
        Todo todo = new Todo();
        todo.setId(ID);
        todo.setUserId(USER);
        todo.setCompleted(false);
        return todo;
    }

    private static void complete(int outcome) {
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCompletion(outcome);
        }
    }
}
