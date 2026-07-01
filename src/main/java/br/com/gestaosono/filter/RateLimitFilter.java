package br.com.gestaosono.filter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Janela deslizante simples por IP, em memória, para conter abuso/força bruta
 * em ambiente single-instance. Não substitui rate limiting de borda (proxy/CDN)
 * em um deploy multi-instância.
 */
@WebFilter("*.xhtml")
public class RateLimitFilter extends HttpFilter {

    private static final int MAX_REQUESTS = 60;
    private static final long WINDOW_MILLIS = 60_000L;

    private final ConcurrentHashMap<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String ip = req.getRemoteAddr();
        long now = System.currentTimeMillis();

        Deque<Long> timestamps = hits.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > WINDOW_MILLIS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_REQUESTS) {
                res.setStatus(429);
                res.setContentType("text/plain;charset=UTF-8");
                res.getWriter().write("Muitas requisições. Tente novamente em instantes.");
                return;
            }
            timestamps.addLast(now);
        }

        chain.doFilter(req, res);
    }
}
