package com.socialapp.api_gateway.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitingFilter implements GlobalFilter, Ordered {

    // One bucket per identifier (userId if authenticated, IP if not),
    // held in memory. Fine for a single-instance portfolio project;
    // a real multi-instance deployment would back this with Redis instead
    // so all Gateway instances share the same rate-limit state.
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    private static final int CAPACITY = 20;   // max requests
    private static final Duration REFILL_PERIOD = Duration.ofMinutes(1);   // per this window

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String identifier = resolveIdentifier(exchange);
        Bucket bucket = buckets.computeIfAbsent(identifier, k -> newBucket());

        if (bucket.tryConsume(1)) {
            return chain.filter(exchange);
        }

        return tooManyRequests(exchange);
    }

    private Bucket newBucket() {
        Bandwidth limit = Bandwidth.classic(CAPACITY, Refill.greedy(CAPACITY, REFILL_PERIOD));
        return Bucket.builder().addLimit(limit).build();
    }

    // Prefer the authenticated user's id (set by JwtAuthenticationFilter as
    // X-User-Id) if present, otherwise fall back to their IP address -
    // covers both logged-in and not-yet-logged-in requests (like login itself).
    private String resolveIdentifier(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        List<String> userIdHeader = request.getHeaders().get("X-User-Id");
        if (userIdHeader != null && !userIdHeader.isEmpty()) {
            return "user:" + userIdHeader.get(0);
        }
        String ip = request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
        return "ip:" + ip;
    }

    private Mono<Void> tooManyRequests(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().add("Content-Type", "application/json");
        String body = "{\"error\": \"Rate limit exceeded. Try again shortly.\"}";
        return response.writeWith(
                Mono.just(response.bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return 0;   // runs AFTER JwtAuthenticationFilter (order -1), so
        // X-User-Id is already set by the time this filter runs
    }
}