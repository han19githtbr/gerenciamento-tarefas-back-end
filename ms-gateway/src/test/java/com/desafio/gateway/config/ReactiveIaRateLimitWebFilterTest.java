package com.desafio.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

class ReactiveIaRateLimitWebFilterTest {

    @Test
    void blocksRequestsAboveConfiguredLimitWith429() {
        ReactiveIaRateLimitWebFilter filter = new ReactiveIaRateLimitWebFilter();
        ReflectionTestUtils.setField(filter, "enabled", true);
        ReflectionTestUtils.setField(filter, "requestsPerMinute", 2);

        WebFilterChain passChain = exchange -> Mono.empty();

        for (int i = 0; i < 2; i++) {
            MockServerWebExchange exchange = MockServerWebExchange.from(
                    MockServerHttpRequest.post("/ia/gerar-descricao").header("X-Forwarded-For", "10.0.0.5"));
            filter.filter(exchange, passChain).block();
            assertThat(exchange.getResponse().getStatusCode()).isNull();
        }

        MockServerWebExchange blocked = MockServerWebExchange.from(
                MockServerHttpRequest.post("/ia/gerar-descricao").header("X-Forwarded-For", "10.0.0.5"));
        filter.filter(blocked, passChain).block();
        assertThat(blocked.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }
}
