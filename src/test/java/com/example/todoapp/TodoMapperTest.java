package com.example.todoapp;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest(properties = "spring.test.database.replace=NONE")
@ActiveProfiles("test")
@Transactional
class TodoMapperTest {

    @Autowired
    private TodoMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void createOwners() {
        jdbc.update("INSERT INTO users (id, username, password) VALUES (701, 'mapper-owner', 'unused')");
        jdbc.update("INSERT INTO users (id, username, password) VALUES (702, 'mapper-other', 'unused')");
    }

    @Test
    @DisplayName("登録でIDが付き、保存された優先度と所有者を取得できる")
    void insertsAndFindsOwnedTodo() {
        Todo todo = insert(701, "Read a book", Priority.HIGH);
        assertThat(todo.getId()).isNotNull();
        assertThat(mapper.findById(todo.getId(), 701).getPriority()).isEqualTo(Priority.HIGH);
        assertThat(mapper.findOwnerId(todo.getId())).isEqualTo(701);
        assertThat(mapper.findById(todo.getId(), 702)).isNull();
    }

    @Test
    @DisplayName("更新と論理削除・復元に所有者が必要で、削除中は通常の取得から外れる")
    void updatesDeletesAndRestores() {
        Todo todo = insert(701, "Before", Priority.HIGH);
        todo.setTitle("After");
        todo.setPriority(Priority.LOW);
        todo.setCompleted(true);
        mapper.update(todo);
        assertThat(mapper.findById(todo.getId(), 701).getTitle()).isEqualTo("After");
        assertThat(mapper.findById(todo.getId(), 701).getPriority()).isEqualTo(Priority.LOW);

        mapper.softDeleteById(todo.getId(), 702);
        assertThat(mapper.findById(todo.getId(), 701)).isNotNull();
        mapper.softDeleteById(todo.getId(), 701);
        assertThat(mapper.findById(todo.getId(), 701)).isNull();
        assertThat(mapper.lockById(todo.getId(), 701).getDeletedAt()).isNotNull();
        mapper.restoreById(todo.getId(), 701);
        assertThat(mapper.findById(todo.getId(), 701).getDeletedAt()).isNull();
    }

    @Test
    @DisplayName("検索対象と件数が本人の項目に限られ、並び替えと取得範囲が反映される")
    void searchesWithCountAndOffset() {
        insert(701, "plan A", Priority.HIGH);
        Todo second = insert(701, "plan B", Priority.LOW);
        insert(701, "unrelated", Priority.MEDIUM);
        insert(702, "plan for another user", Priority.MEDIUM);

        assertThat(mapper.countSearch(701, "plan", null, null, null, true, false)).isEqualTo(2);
        assertThat(mapper.search(701, "plan", null, "asc", "priority", "asc",
                null, null, true, false, 1, 1)).extracting(Todo::getId).containsExactly(second.getId());
    }

    @Test
    @DisplayName("一括削除は本人の選択項目だけを対象にする")
    void limitsBulkDeleteToOwner() {
        Todo mine = insert(701, "Mine", Priority.HIGH);
        Todo other = insert(702, "Other", Priority.LOW);
        List<Long> ids = List.of(mine.getId(), other.getId());
        assertThat(mapper.hasOtherOwners(701, ids)).isTrue();
        assertThat(mapper.lockActiveIds(701, ids)).containsExactly(mine.getId());
        assertThat(mapper.softDeleteByIds(701, ids)).isEqualTo(1);
        assertThat(mapper.findById(other.getId(), 702)).isNotNull();
    }

    @Test
    @DisplayName("詳細では子を取得し、親を物理削除すると子も削除される")
    void loadsChildrenAndCascadesPhysicalDeletion() {
        Todo parent = insert(701, "Parent", Priority.HIGH);
        Todo child = new Todo();
        child.setUserId(701L);
        child.setParentId(parent.getId());
        child.setTitle("Child");
        child.setCategory("資格");
        child.setPriority(Priority.HIGH);
        mapper.insert(child);
        assertThat(mapper.findWithSubtasks(parent.getId(), 701).getSubtasks())
                .extracting(Todo::getId).containsExactly(child.getId());
        assertThat(mapper.findById(child.getId(), 701)).isNull();
        jdbc.update("DELETE FROM todos WHERE id = ?", parent.getId());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM todos WHERE id = ?", Integer.class, child.getId())).isZero();
    }

    private Todo insert(long owner, String title, Priority priority) {
        Todo todo = new Todo();
        todo.setUserId(owner);
        todo.setTitle(title);
        todo.setCategory("資格");
        todo.setPriority(priority);
        mapper.insert(todo);
        return todo;
    }
}
