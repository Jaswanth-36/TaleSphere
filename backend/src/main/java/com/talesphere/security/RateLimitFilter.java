package com.talesphere.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Sliding-window limiter per client IP and sensitive auth endpoint (single-instance, in-memory). */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Set<String> LIMITED = Set.of("/api/auth/login", "/api/auth/register", "/api/auth/verify-otp",
            "/api/auth/resend-otp", "/api/auth/forgot-password", "/api/auth/reset-password", "/api/auth/reactivate", "/api/auth/refresh");
    private final int max;
    private final long windowMs;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public RateLimitFilter(int max, long windowMs) { this.max = max; this.windowMs = windowMs; }

    public boolean allow(String key, long now) {
        Deque<Long> d = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (d) {
            while (!d.isEmpty() && now - d.peekFirst() > windowMs) d.pollFirst();
            if (d.size() >= max) return false;
            d.addLast(now);
        }
        if (hits.size() > 10_000) hits.entrySet().removeIf(e -> e.getValue().isEmpty());
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        if ("POST".equals(req.getMethod()) && LIMITED.contains(path) && !allow(req.getRemoteAddr() + path, System.currentTimeMillis())) {
            res.setStatus(429);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many attempts. Please wait a minute and try again.\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
