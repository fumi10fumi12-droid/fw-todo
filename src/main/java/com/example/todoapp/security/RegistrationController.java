package com.example.todoapp.security;

import java.util.Objects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {

    private final UserManagementService users;

    public RegistrationController(UserManagementService users) {
        this.users = users;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registration", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registration") RegistrationForm form, BindingResult errors) {
        if (!users.isValidPassword(form.getPassword())) {
            errors.rejectValue("password", "validation.password.invalid");
        }
        if (!Objects.equals(form.getPassword(), form.getPasswordConfirmation())) {
            errors.rejectValue("passwordConfirmation", "validation.password.mismatch");
        }
        if (!errors.hasErrors()) {
            try {
                users.register(form.getUsername(), form.getPassword());
                return "redirect:/login?registered";
            } catch (DuplicateKeyException exception) {
                errors.rejectValue("username", "validation.username.duplicate");
            }
        }
        return "register";
    }

    @Getter
    @Setter
    public static class RegistrationForm {
        @NotBlank(message = "{validation.username.required}")
        @Size(max = 100, message = "{validation.username.size}")
        private String username;
        private String password;
        private String passwordConfirmation;
    }
}
