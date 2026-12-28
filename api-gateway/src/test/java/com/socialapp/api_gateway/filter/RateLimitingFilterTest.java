package com.socialapp.api_gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitingFilterTest {

    private RateLimitingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RateLimitingFilter();
    }

    @Test
    void filter_allows20RequestsPerUserThenReturns429() {
        AtomicInteger passed = new AtomicInteger();

        for (int i = 0; i < 20; i++) {
            MockServerWebExchange exchange = MockServerWebExchange.from(
                    MockServerHttpRequest.get("/post-service/api/posts/1")
                            .header("X-User-Id", "10")
                            .build()
            );
            filter.filter(exchange, ex -> {
                passed.incrementAndGet();
                return Mono.empty();
            }).block();
            assertNull(exchange.getResponse().getStatusCode());
        }

        MockServerWebExchange blocked = MockServerWebExchange.from(
                MockServerHttpRequest.get("/post-service/api/posts/1")
                        .header("X-User-Id", "10")
                        .build()
        );
        filter.filter(blocked, ex -> {
            passed.incrementAndGet();
            return Mono.empty();
        }).block();

        assertEquals(20, passed.get());
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, blocked.getResponse().getStatusCode());
    }

    @Test
    void filter_tracksDifferentUsersIndependently() {
        for (int i = 0; i < 20; i++) {
            MockServerWebExchange user1 = MockServerWebExchange.from(
                    MockServerHttpRequest.get("/post-service/api/posts/1")
                            .header("X-User-Id", "1")
                            .build()
            );
            filter.filter(user1, ex -> Mono.empty()).block();
        }

        MockServerWebExchange user2 = MockServerWebExchange.from(
                MockServerHttpRequest.get("/post-service/api/posts/1")
                        .header("X-User-Id", "2")
                        .build()
        );
        AtomicInteger passed = new AtomicInteger();
        filter.filter(user2, ex -> {
            passed.incrementAndGet();
            return Mono.empty();
        }).block();

        assertEquals(1, passed.get());
        assertNull(user2.getResponse().getStatusCode());
    }

    @Test
    void filter_skipsRateLimitForOptionsPreflight() {
        AtomicInteger passed = new AtomicInteger();
        for (int i = 0; i < 25; i++) {
            MockServerWebExchange exchange = MockServerWebExchange.from(
                    MockServerHttpRequest.options("/post-service/api/posts")
                            .header("X-User-Id", "55")
                            .build()
            );
            filter.filter(exchange, ex -> {
                passed.incrementAndGet();
                return Mono.empty();
            }).block();
        }
        assertEquals(25, passed.get());
    }
}
