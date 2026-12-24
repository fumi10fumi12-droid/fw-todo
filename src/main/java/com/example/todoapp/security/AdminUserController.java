package com.example.todoapp.security;

import com.example.todoapp.error.BusinessException;
import com.example.todoapp.UiMessages;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserManagementService users;
    private final UiMessages messages;

    public AdminUserController(UserManagementService users, UiMessages messages) {
        this.users = users;
        this.messages = messages;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", users.list());
        model.addAttribute("currentUserId", TodoUser.currentId());
        return "admin-users";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable long id, Model model) {
        UserAccount account = users.find(id);
        EditForm form = new EditForm();
        form.setRole(account.role());
        form.setEnabled(account.enabled());
        model.addAttribute("account", account);
        model.addAttribute("editForm", form);
        return "admin-user-edit";
    }

    @PostMapping("/{id}/edit")
    public String edit(@PathVariable long id, @Valid @ModelAttribute("editForm") EditForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        UserAccount account = users.find(id);
        String password = form.getNewPassword() == null ? "" : form.getNewPassword();
        if (!password.isEmpty() && !users.isValidPassword(password)) {
            errors.rejectValue("newPassword", "validation.password.reset");
        }
        if (!errors.hasErrors()) {
            try {
                users.update(id, form.getRole(), form.isEnabled(), password);
                redirect.addFlashAttribute("message", messages.get("user.saved"));
                return "redirect:/admin/users";
            } catch (BusinessException exception) {
                errors.reject(exception.getMessage());
            }
        }
        model.addAttribute("account", account);
        return "admin-user-edit";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        try {
            users.delete(id);
            redirect.addFlashAttribute("message", messages.get("user.deleted"));
        } catch (BusinessException exception) {
            redirect.addFlashAttribute("message", messages.get(exception.getMessage()));
        }
        return "redirect:/admin/users";
    }

    @Getter
    @Setter
    public static class EditForm {
        @NotNull(message = "{validation.role.required}")
        @Pattern(regexp = "USER|ADMIN", message = "{validation.role.invalid}")
        private String role;
        private boolean enabled;
        private String newPassword;
    }
}
