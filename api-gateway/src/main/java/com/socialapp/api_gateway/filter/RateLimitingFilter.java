package com.socialapp.api_gateway.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class RateLimitingFilter implements GlobalFilter, Ordered {

    private static final long BUCKET_TTL_MILLIS = Duration.ofMinutes(10).toMillis();
    private static final int CLEANUP_THRESHOLD = 1000;

    private final int authenticatedCapacity;
    private final int anonymousCapacity;
    private final Duration refillPeriod;

    private final Map<String, BucketEntry> buckets = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanupMillis = new AtomicLong(System.currentTimeMillis());

    @Autowired
    public RateLimitingFilter(
            @Value("${rate-limit.authenticated-capacity:120}") int authenticatedCapacity,
            @Value("${rate-limit.anonymous-capacity:30}") int anonymousCapacity,
            @Value("${rate-limit.refill-minutes:1}") long refillMinutes) {
        this(authenticatedCapacity, anonymousCapacity, Duration.ofMinutes(Math.max(1, refillMinutes)));
    }

    public RateLimitingFilter() {
        this(120, 30, Duration.ofMinutes(1));
    }

    RateLimitingFilter(int authenticatedCapacity, int anonymousCapacity, Duration refillPeriod) {
        this.authenticatedCapacity = authenticatedCapacity;
        this.anonymousCapacity = anonymousCapacity;
        this.refillPeriod = refillPeriod;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }

        long now = System.currentTimeMillis();
        maybeEvictStaleBuckets(now);

        String userId = exchange.getRequest().getHeaders().getFirst(JwtAuthenticationFilter.USER_ID_HEADER);
        boolean isAuthenticated = userId != null && !userId.isBlank();
        String identifier = resolveIdentifier(exchange, userId, isAuthenticated);
        int capacity = isAuthenticated ? authenticatedCapacity : anonymousCapacity;

        BucketEntry entry = buckets.compute(identifier, (key, existing) -> {
            if (existing == null || now - existing.lastAccessMillis > BUCKET_TTL_MILLIS) {
                return new BucketEntry(newBucket(capacity), now);
            }
            existing.lastAccessMillis = now;
            return existing;
        });

        ConsumptionProbe probe = entry.bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            exchange.getResponse().getHeaders().set("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
            return chain.filter(exchange);
        }

        long waitSeconds = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
        return tooManyRequests(exchange, waitSeconds);
    }

    private void maybeEvictStaleBuckets(long now) {
        if (buckets.size() < CLEANUP_THRESHOLD) {
            return;
        }
        long previous = lastCleanupMillis.get();
        if (now - previous < refillPeriod.toMillis()) {
            return;
        }
        if (lastCleanupMillis.compareAndSet(previous, now)) {
            buckets.entrySet().removeIf(e -> now - e.getValue().lastAccessMillis > BUCKET_TTL_MILLIS);
        }
    }

    private Bucket newBucket(int capacity) {
        Bandwidth limit = Bandwidth.classic(capacity, Refill.greedy(capacity, refillPeriod));
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveIdentifier(ServerWebExchange exchange, String userId, boolean isAuthenticated) {
        if (isAuthenticated) {
            return "user:" + userId;
        }
        ServerHttpRequest request = exchange.getRequest();
        String ip = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
        return "ip:" + ip;
    }

    private Mono<Void> tooManyRequests(ServerWebExchange exchange, long retryAfterSeconds) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));
        byte[] bytes = ("{\"error\":\"Rate limit exceeded. Try again in " + retryAfterSeconds + "s.\"}")
                .getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        return 0;
    }

    private static final class BucketEntry {
        private final Bucket bucket;
        private volatile long lastAccessMillis;

        private BucketEntry(Bucket bucket, long lastAccessMillis) {
            this.bucket = bucket;
            this.lastAccessMillis = lastAccessMillis;
        }
    }
}
