package com.agrisync.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private final int maxRequestsPerMinute;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(@Value("${agrisync.rate-limit.auth-per-minute:20}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if ("POST".equalsIgnoreCase(request.getMethod())
                && (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/register"))) {
            String key = request.getRemoteAddr() + ":" + path;
            long minute = System.currentTimeMillis() / 60_000L;
            Window w = windows.compute(key, (k, existing) -> {
                if (existing == null || existing.minute != minute) {
                    return new Window(minute, new AtomicInteger(1));
                }
                existing.count.incrementAndGet();
                return existing;
            });
            if (w.count.get() > maxRequestsPerMinute) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":429,\"message\":\"Too many authentication attempts. Please wait a minute.\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private record Window(long minute, AtomicInteger count) {}
}
