package com.farmlink.config;

import com.farmlink.model.User;
import com.farmlink.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CredentialsVersionFilter extends OncePerRequestFilter {

    public static final String SESSION_KEY = "farmlink.credentialsVersion";

    private final UserRepository users;

    public CredentialsVersionFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (session != null && auth != null && session.getAttribute(SESSION_KEY) instanceof Integer version) {
            boolean current = users.findByEmail(auth.getName())
                    .filter(User::isEnabled)
                    .map(u -> u.getCredentialsVersion() == version)
                    .orElse(false);
            if (!current) {
                session.invalidate();
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
