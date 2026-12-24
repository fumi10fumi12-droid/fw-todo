package com.example.todoapp;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import com.example.todoapp.security.TodoOwnershipMigration;
import com.example.todoapp.security.TodoUser;
import com.example.todoapp.security.UserManagementMigration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TodoControllerIntegrationTest {

    private static final TodoUser ACCOUNT =
            new TodoUser(501, "test-owner", "unused", "USER", true, LocalDateTime.of(2026, 1, 1, 0, 0));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private TodoOwnershipMigration ownershipMigration;

    @MockitoBean
    private UserManagementMigration userManagementMigration;

    @MockitoBean
    private SubtaskSchemaMigration subtaskSchemaMigration;

    @MockitoBean
    private TimeTrackingMigration timeTrackingMigration;

    @MockitoBean
    private ArchiveSchemaMigration archiveSchemaMigration;

    @MockitoBean
    private TodoAuditService todoAuditService;

    @Autowired
    private TodoMapper todoMapper;

    @Autowired
    private ActivityMapper activityMapper;

    @BeforeEach
    void insertAccount() {
        jdbc.update("INSERT INTO users (id, username, password, updated_at) VALUES (?, ?, ?, ?)",
                ACCOUNT.getId(), ACCOUNT.getUsername(), ACCOUNT.getPassword(), Timestamp.valueOf(ACCOUNT.getUpdatedAt()));
    }

    @Test
    @DisplayName("未ログインで一覧を開くとログインへ移動する")
    void redirectsToLogin() throws Exception {
        mvc.perform(get("/todos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @DisplayName("ログイン前でもログイン画面の言語をURLで切り替えられる")
    void localizesPublicLogin() throws Exception {
        mvc.perform(get("/login").queryParam("lang", "en"))
                .andExpect(status().isOk()).andExpect(view().name("login"))
                .andExpect(content().string(containsString("Sign in")));
    }

    @Test
    @DisplayName("日本語が初期表示で、英語を選ぶと次のリクエストにも引き継がれる")
    void selectsLanguageForSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/todos").with(user(ACCOUNT)).session(session))
                .andExpect(status().isOk()).andExpect(view().name("todos"))
                .andExpect(content().string(containsString("やること一覧")));
        mvc.perform(get("/todos").param("lang", "en").param("keyword", "A+B").with(user(ACCOUNT)).session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("To-do list")))
                .andExpect(content().string(containsString("keyword=A%2BB")));
        mvc.perform(get("/todos/new").with(user(ACCOUNT)).session(session))
                .andExpect(status().isOk()).andExpect(view().name("create"))
                .andExpect(content().string(containsString("Create to-do")));
        mvc.perform(get("/calendar").param("year", "2026").param("month", "12").with(user(ACCOUNT)).session(session))
                .andExpect(status().isOk()).andExpect(view().name("calendar"))
                .andExpect(content().string(containsString("December 2026")))
                .andExpect(content().string(containsString("Could not load holidays.")));
    }

    @Test
    @DisplayName("有効な入力をPOSTすると登録確認が表示される")
    void opensCreateConfirmation() throws Exception {
        mvc.perform(post("/todos/confirm").with(user(ACCOUNT)).with(csrf())
                        .param("title", "Review tasks").param("category", "資格").param("priority", "HIGH"))
                .andExpect(status().isOk()).andExpect(view().name("create-confirm"))
                .andExpect(content().string(containsString("Review tasks")));
    }

    @Test
    @DisplayName("英語を選ぶと、未入力のタイトルに英語のエラーが表示される")
    void localizesValidationError() throws Exception {
        mvc.perform(post("/todos/confirm").with(user(ACCOUNT)).with(csrf())
                        .param("lang", "en").param("title", "").param("category", "資格").param("priority", "HIGH"))
                .andExpect(status().isOk()).andExpect(view().name("create"))
                .andExpect(model().attributeHasFieldErrors("todo", "title"))
                .andExpect(content().string(containsString("Enter a to-do title")));
    }

    @Test
    @DisplayName("CSRFトークンがないPOSTは拒否される")
    void rejectsPostWithoutCsrf() throws Exception {
        mvc.perform(post("/todos/confirm").with(user(ACCOUNT))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("サブタスクの追加・完了・削除に応じて親タスクと進捗が更新される")
    void updatesSubtaskProgress() throws Exception {
        Long parent = createParent("親タスク");
        addSubtask(parent, "先にすること");
        addSubtask(parent, "後ですること");
        var subtasks = todoMapper.findWithSubtasks(parent, ACCOUNT.getId()).getSubtasks();
        Long first = subtasks.get(0).getId();
        Long second = subtasks.get(1).getId();
        mvc.perform(post("/todo/{id}/subtasks", first).with(user(ACCOUNT)).with(csrf()).param("title", "孫"))
                .andExpect(status().isNotFound());

        toggle(parent, first);
        mvc.perform(get("/todos/{id}", parent).param("lang", "en").with(user(ACCOUNT)))
                .andExpect(status().isOk()).andExpect(view().name("todo-detail"))
                .andExpect(content().string(containsString("1 of 2 complete (50%)")));
        toggle(parent, second);
        org.assertj.core.api.Assertions.assertThat(todoMapper.findById(parent, ACCOUNT.getId()).getCompleted()).isTrue();
        toggle(parent, first);
        org.assertj.core.api.Assertions.assertThat(todoMapper.findById(parent, ACCOUNT.getId()).getCompleted()).isFalse();
        mvc.perform(post("/todo/{id}/subtasks/{child}/delete", parent, first).with(user(ACCOUNT)).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/todos/" + parent));
        Todo refreshed = todoMapper.findWithSubtasks(parent, ACCOUNT.getId());
        org.assertj.core.api.Assertions.assertThat(refreshed.getSubtasks()).extracting(Todo::getId).containsExactly(second);
        org.assertj.core.api.Assertions.assertThat(refreshed.getCompleted()).isTrue();
    }

    @Test
    @DisplayName("別の親のサブタスクは操作できず、通常の一覧にも混ざらない")
    void keepsSubtasksUnderTheirOwnParent() throws Exception {
        Long firstParent = createParent("親1");
        Long secondParent = createParent("親2");
        addSubtask(firstParent, "確認用の子");
        Long child = todoMapper.findWithSubtasks(firstParent, ACCOUNT.getId()).getSubtasks().getFirst().getId();
        mvc.perform(post("/todo/{id}/subtasks/{child}/toggle", secondParent, child).with(user(ACCOUNT)).with(csrf()))
                .andExpect(status().isNotFound());
        org.assertj.core.api.Assertions.assertThat(todoMapper.findSubtask(child, firstParent, ACCOUNT.getId()).getCompleted())
                .isFalse();
        mvc.perform(get("/todos").with(user(ACCOUNT))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("確認用の子"))));
    }

    @Test
    @DisplayName("親タスクと選択したサブタスクを未完了で複製する")
    void duplicatesTodoWithOptionalSubtasks() throws Exception {
        Long parent = createParent("複製元");
        addSubtask(parent, "子の複製元");
        Long child = todoMapper.findWithSubtasks(parent, ACCOUNT.getId()).getSubtasks().getFirst().getId();
        toggle(parent, child);

        mvc.perform(post("/todo/{id}/duplicate", parent).with(user(ACCOUNT)).with(csrf())
                        .param("includeSubtasks", "true"))
                .andExpect(status().is3xxRedirection());

        Long copyId = jdbc.queryForObject("SELECT id FROM todos WHERE user_id = ? AND title = ? AND parent_id IS NULL",
                Long.class, ACCOUNT.getId(), "複製元（コピー）");
        Todo copy = todoMapper.findById(copyId, ACCOUNT.getId());
        org.assertj.core.api.Assertions.assertThat(copy).isNotNull();
        org.assertj.core.api.Assertions.assertThat(copy.getTitle()).isEqualTo("複製元（コピー）");
        org.assertj.core.api.Assertions.assertThat(copy.getCompleted()).isFalse();
        Todo copyWithChildren = todoMapper.findWithSubtasks(copy.getId(), ACCOUNT.getId());
        org.assertj.core.api.Assertions.assertThat(copyWithChildren.getSubtasks()).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(copyWithChildren.getSubtasks().getFirst().getTitle())
                .isEqualTo("子の複製元（コピー）");
        org.assertj.core.api.Assertions.assertThat(copyWithChildren.getSubtasks().getFirst().getCompleted()).isFalse();
    }

    @Test
    @DisplayName("選択した自分のタスクだけを一括で完了にする")
    void bulkUpdatesStatusForOwnedTodos() throws Exception {
        Long first = createParent("一括対象1");
        Long second = createParent("一括対象2");
        mvc.perform(post("/todo/bulk-status").with(user(ACCOUNT)).with(csrf())
                        .param("selectedIds", first.toString(), second.toString()).param("newStatus", "true"))
                .andExpect(status().is3xxRedirection());
        org.assertj.core.api.Assertions.assertThat(todoMapper.findById(first, ACCOUNT.getId()).getCompleted()).isTrue();
        org.assertj.core.api.Assertions.assertThat(todoMapper.findById(second, ACCOUNT.getId()).getCompleted()).isTrue();
    }

    @Test
    @DisplayName("AOPが作成操作をアクティビティとして記録する")
    void recordsTodoCreationAfterServiceReturns() throws Exception {
        mvc.perform(post("/todos").with(user(ACCOUNT)).with(csrf())
                        .param("title", "AOP記録確認").param("category", "資格").param("priority", "MEDIUM"))
                .andExpect(status().is3xxRedirection());
        org.assertj.core.api.Assertions.assertThat(activityMapper.findRecent(ACCOUNT.getId(), "CREATE"))
                .anySatisfy(activity -> org.assertj.core.api.Assertions.assertThat(activity.getTargetTitle()).isEqualTo("AOP記録確認"));
    }

    @Test
    @DisplayName("Excelを日付付きファイル名でダウンロードできる")
    void exportsExcel() throws Exception {
        mvc.perform(get("/export/excel").with(user(ACCOUNT)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("todos_")))
                .andExpect(header().string("Content-Disposition", containsString(".xlsx")))
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @Test
    @DisplayName("日本語フォントを埋め込んだPDFを日付付きファイル名でダウンロードできる")
    void exportsJapanesePdf() throws Exception {
        mvc.perform(get("/export/pdf").with(user(ACCOUNT)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("todos_")))
                .andExpect(header().string("Content-Disposition", containsString(".pdf")))
                .andExpect(content().contentType("application/pdf"));
    }

    private Long createParent(String title) {
        Todo parent = new Todo();
        parent.setUserId(ACCOUNT.getId());
        parent.setTitle(title);
        parent.setCategory("資格");
        parent.setPriority(Priority.MEDIUM);
        todoMapper.insert(parent);
        return parent.getId();
    }

    private void addSubtask(Long parent, String title) throws Exception {
        mvc.perform(post("/todo/{id}/subtasks", parent).with(user(ACCOUNT)).with(csrf()).param("title", title))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/todos/" + parent));
    }

    private void toggle(Long parent, Long child) throws Exception {
        mvc.perform(post("/todo/{id}/subtasks/{child}/toggle", parent, child).with(user(ACCOUNT)).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/todos/" + parent));
    }
}
