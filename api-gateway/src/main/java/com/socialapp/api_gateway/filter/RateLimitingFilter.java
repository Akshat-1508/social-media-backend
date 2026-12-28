package com.socialapp.api_gateway.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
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
import java.util.concurrent.atomic.AtomicLong;

@Component
public class RateLimitingFilter implements GlobalFilter, Ordered {

    private static final int CAPACITY = 20;
    private static final Duration REFILL_PERIOD = Duration.ofMinutes(1);
    private static final long BUCKET_TTL_MILLIS = Duration.ofMinutes(10).toMillis();
    private static final int CLEANUP_THRESHOLD = 1000;

    private final Map<String, BucketEntry> buckets = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanupMillis = new AtomicLong(System.currentTimeMillis());

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }

        long now = System.currentTimeMillis();
        maybeEvictStaleBuckets(now);

        String identifier = resolveIdentifier(exchange);
        BucketEntry entry = buckets.compute(identifier, (key, existing) -> {
            if (existing == null || now - existing.lastAccessMillis > BUCKET_TTL_MILLIS) {
                return new BucketEntry(newBucket(), now);
            }
            existing.lastAccessMillis = now;
            return existing;
        });

        if (entry.bucket.tryConsume(1)) {
            return chain.filter(exchange);
        }

        return tooManyRequests(exchange);
    }

    private void maybeEvictStaleBuckets(long now) {
        if (buckets.size() < CLEANUP_THRESHOLD) {
            return;
        }
        long previous = lastCleanupMillis.get();
        if (now - previous < REFILL_PERIOD.toMillis()) {
            return;
        }
        if (lastCleanupMillis.compareAndSet(previous, now)) {
            buckets.entrySet().removeIf(e -> now - e.getValue().lastAccessMillis > BUCKET_TTL_MILLIS);
        }
    }

    private Bucket newBucket() {
        Bandwidth limit = Bandwidth.classic(CAPACITY, Refill.greedy(CAPACITY, REFILL_PERIOD));
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveIdentifier(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        String userId = request.getHeaders().getFirst(JwtAuthenticationFilter.USER_ID_HEADER);
        if (userId != null && !userId.isBlank()) {
            return "user:" + userId;
        }
        String ip = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
        return "ip:" + ip;
    }

    private Mono<Void> tooManyRequests(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = "{\"error\":\"Rate limit exceeded. Try again shortly.\"}"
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
