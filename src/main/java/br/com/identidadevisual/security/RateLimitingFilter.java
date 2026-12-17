package br.com.identidadevisual.security;

import br.com.identidadevisual.config.SecurityProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Filtro Token-Bucket em memoria por cliente para proteger rotas /api/v1/**
 * contra abuso de cota LLM e renderizacao intensiva de PDF.
 */
@Component
@Order(2)
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_NANOS = TimeUnit.MINUTES.toNanos(1);
    private static final long STALE_BUCKET_NANOS = TimeUnit.MINUTES.toNanos(10);

    private record BucketKey(String clientId, String tier) {
    }

    private static final class TokenBucket {
        private final int capacity;
        private double tokens;
        private long lastRefillNanos;

        TokenBucket(int capacity, long nowNanos) {
            this.capacity = capacity;
            this.tokens = capacity;
            this.lastRefillNanos = nowNanos;
        }

        synchronized ConsumeResult tryConsume(long nowNanos) {
            long elapsed = Math.max(0L, nowNanos - lastRefillNanos);
            double refill = ((double) elapsed / WINDOW_NANOS) * capacity;
            if (refill > 0) {
                tokens = Math.min(capacity, tokens + refill);
                lastRefillNanos = nowNanos;
            }
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return new ConsumeResult(true, (int) Math.floor(tokens), 0L);
            }
            double deficit = 1.0 - tokens;
            long retryAfterSeconds = Math.max(1L, (long) Math.ceil((deficit / capacity) * 60.0));
            return new ConsumeResult(false, 0, retryAfterSeconds);
        }

        synchronized boolean isStale(long nowNanos) {
            return (nowNanos - lastRefillNanos) > STALE_BUCKET_NANOS;
        }
    }

    private record ConsumeResult(boolean allowed, int remaining, long retryAfterSeconds) {
    }

    private final SecurityProperties securityProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<BucketKey, TokenBucket> buckets = new ConcurrentHashMap<>();

    public RateLimitingFilter(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!securityProperties.rateLimitEnabled()) {
            return true;
        }
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean isChatEndpoint = isChatRoute(path);
        String tier = isChatEndpoint ? "chat" : "api";
        int limit = isChatEndpoint ? securityProperties.chatRequestsPerMinute() : securityProperties.requestsPerMinute();

        String clientId = resolveClientId(request);
        long nowNanos = System.nanoTime();
        TokenBucket bucket = buckets.computeIfAbsent(new BucketKey(clientId, tier), _ -> new TokenBucket(limit, nowNanos));
        ConsumeResult result = bucket.tryConsume(nowNanos);

        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));

        if (!result.allowed()) {
            response.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            writeRateLimitProblem(request, response, result.retryAfterSeconds());
            return;
        }

        filterChain.doFilter(request, response);
    }

    @Scheduled(fixedDelay = 300_000)
    public void evictStaleBuckets() {
        long nowNanos = System.nanoTime();
        buckets.entrySet().removeIf(entry -> entry.getValue().isStale(nowNanos));
    }

    private static boolean isChatRoute(String path) {
        return path != null && (path.endsWith("/messages")
                || path.endsWith("/messages/multipart")
                || path.endsWith("/messages/stream"));
    }

    private static String resolveClientId(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = comma >= 0 ? forwarded.substring(0, comma) : forwarded;
            if (!first.isBlank()) {
                return first.trim();
            }
        }
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr == null || remoteAddr.isBlank()) ? "unknown" : remoteAddr;
    }

    private void writeRateLimitProblem(
            HttpServletRequest request,
            HttpServletResponse response,
            long retryAfterSeconds
    ) throws IOException {
        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "urn:identidade-visual:error:rate-limit-exceeded");
        problem.put("title", "Limite de requisicoes excedido");
        problem.put("status", HttpStatus.TOO_MANY_REQUESTS.value());
        problem.put("detail", "Muitas requisicoes para este endpoint. Tente novamente em %d segundo(s)."
                .formatted(retryAfterSeconds));
        problem.put("instance", request.getRequestURI());
        problem.put("timestamp", Instant.now().toString());

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType("application/problem+json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(problem));
    }
}
