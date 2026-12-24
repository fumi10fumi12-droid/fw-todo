package com.example.todoapp.security;

import java.io.IOException;
import java.util.Objects;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

public class AccountStatusFilter extends OncePerRequestFilter {

    private final UserMapper users;
    private final SecurityContextLogoutHandler logout = new SecurityContextLogoutHandler();

    public AccountStatusFilter(UserMapper users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TodoUser user) {
            UserAccount current = users.findById(user.getId());
            if (current == null || !current.enabled() || !Objects.equals(current.updatedAt(), user.getUpdatedAt())) {
                logout.logout(request, response, auth);
            }
        }
        chain.doFilter(request, response);
    }
}
