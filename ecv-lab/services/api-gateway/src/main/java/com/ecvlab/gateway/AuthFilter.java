package com.ecvlab.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Authentication: every request to /api/** must carry a valid token.
 * The caller's identity is stored as request attributes; the routes then
 * pass it to the microservices as X-User-Id / X-Username headers.
 */
@Component
public class AuthFilter extends OncePerRequestFilter {
    static final String USER_ID = "auth.userId";
    static final String USERNAME = "auth.username";

    private final TokenService tokenService;

    public AuthFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var account = tokenService.resolve(request.getHeader("Authorization"));
        if (account.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"missing or invalid token - log in first\"}");
            return;
        }
        request.setAttribute(USER_ID, account.get().getUserId());
        request.setAttribute(USERNAME, account.get().getUsername());
        chain.doFilter(request, response);
    }
}
