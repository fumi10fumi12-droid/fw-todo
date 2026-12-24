package com.example.todoapp.security;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/register")
public class RegistrationController {
    @RequestMapping
    public String redirectToTodos() {
        return "redirect:/todos";
    }
}
