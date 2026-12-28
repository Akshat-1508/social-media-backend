package com.socialapp.api_gateway.filter;

import com.socialapp.api_gateway.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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
import java.util.List;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_HEADER = "X-User-Id";

    private final JwtUtil jwtUtil;

    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth-service/api/auth/register",
            "/auth-service/api/auth/login"
    );

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Always strip any client-supplied X-User-Id header to prevent identity or rate-limit spoofing
        ServerHttpRequest sanitizedRequest = exchange.getRequest().mutate()
                .headers(headers -> headers.remove(USER_ID_HEADER))
                .build();
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();

        // Allow CORS preflight requests through without authentication
        if (HttpMethod.OPTIONS.equals(sanitizedRequest.getMethod())) {
            return chain.filter(sanitizedExchange);
        }

        String path = sanitizedRequest.getURI().getPath();
        if (isPublicPath(path)) {
            return chain.filter(sanitizedExchange);
        }

        String authHeader = sanitizedRequest.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(sanitizedExchange, "Missing or malformed Authorization header");
        }

        String token = authHeader.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.validateAndExtractClaims(token);
        } catch (JwtException | IllegalArgumentException e) {
            return unauthorized(sanitizedExchange, "Invalid or expired token");
        }

        Long userId = claims.get("userId", Long.class);
        if (userId == null) {
            return unauthorized(sanitizedExchange, "Token missing userId claim");
        }

        // Overwrite header with the verified userId from the signed token
        ServerHttpRequest authenticatedRequest = sanitizedRequest.mutate()
                .headers(headers -> headers.set(USER_ID_HEADER, String.valueOf(userId)))
                .build();

        return chain.filter(sanitizedExchange.mutate().request(authenticatedRequest).build());
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = ("{\"error\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    private boolean isPublicPath(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
