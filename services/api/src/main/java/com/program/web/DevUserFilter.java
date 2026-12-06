package com.program.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.List;

/**
 * Local profile only. The prod security chain does not install this filter.
 * The caller's identity is the {@code X-Dev-User} header.
 */
public final class DevUserFilter extends org.springframework.web.filter.OncePerRequestFilter {

    public static final String HEADER = "X-Dev-User";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (HttpMethod.GET.matches(request.getMethod()) && "/api/health".equals(path)) {
            chain.doFilter(request, response);
            return;
        }
        if (path.startsWith("/v3/api-docs") || path.startsWith("/swagger-ui")) {
            chain.doFilter(request, response);
            return;
        }
        String sub = request.getHeader(HEADER);
        if (sub == null || sub.isBlank() || sub.trim().length() > 80) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"unauthenticated\",\"message\":\"Sign in is required.\"}");
            return;
        }
        var authentication = new UsernamePasswordAuthenticationToken(
                sub.trim(),
                "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_COACH"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
