package com.example.todoapp.security;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.example.todoapp.error.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserManagementService {

    private final UserMapper users;
    private final PasswordEncoder passwords;

    public UserManagementService(UserMapper users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    public void register(String username, String password) {
        users.insert(username.strip(), passwords.encode(password));
    }

    public boolean isValidPassword(String password) {
        return password != null && !password.isBlank()
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<UserAccount> list() {
        return users.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserAccount find(long id) {
        return requireUser(users.findById(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void update(long id, String role, boolean enabled, String newPassword) {
        List<Long> admins = lockAdminsForChange();
        UserAccount account = requireUser(users.lockById(id));
        if ((!enabled || !"ADMIN".equals(role)) && isLastAdmin(account, admins)) {
            throw new BusinessException("user.admin.lastChange");
        }
        String passwordHash = newPassword.isEmpty() ? null : passwords.encode(newPassword);
        users.update(id, role, enabled, passwordHash);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long id) {
        if (id == TodoUser.currentId()) {
            throw new AccessDeniedException("自分のアカウントは削除できません");
        }
        List<Long> admins = lockAdminsForChange();
        UserAccount account = requireUser(users.lockById(id));
        if (isLastAdmin(account, admins)) {
            throw new BusinessException("user.admin.lastDelete");
        }
        users.deleteTodos(id);
        users.deleteUser(id);
    }

    private static boolean isLastAdmin(UserAccount user, List<Long> admins) {
        return admins.size() == 1 && admins.getFirst() == user.id();
    }

    private List<Long> lockAdminsForChange() {
        List<Long> admins = users.lockEnabledAdmins();
        if (!admins.contains(TodoUser.currentId())) {
            throw new AccessDeniedException("有効な管理者だけがユーザー情報を変更できます");
        }
        return admins;
    }

    private static UserAccount requireUser(UserAccount user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "ユーザーが見つかりません");
        }
        return user;
    }
}
