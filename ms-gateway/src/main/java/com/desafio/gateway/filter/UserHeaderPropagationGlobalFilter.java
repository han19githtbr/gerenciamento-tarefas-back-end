package com.desafio.gateway.filter;

import com.desafio.common.security.GatewaySecurityHeaders;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Propaga X-Correlation-Id e injeta X-User-Email / X-User-Roles confiaveis
 * nos requests encaminhados aos microservicos, removendo headers forjados pelo cliente.
 */
@Component
public class UserHeaderPropagationGlobalFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String existingCorrelation = exchange.getRequest().getHeaders()
                .getFirst(GatewaySecurityHeaders.HEADER_CORRELATION_ID);
        String correlationId = (existingCorrelation == null || existingCorrelation.isBlank())
                ? UUID.randomUUID().toString()
                : existingCorrelation;

        exchange.getResponse().getHeaders().set(GatewaySecurityHeaders.HEADER_CORRELATION_ID, correlationId);

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .map(auth -> mutateExchange(exchange, correlationId, auth))
                .defaultIfEmpty(mutateExchange(exchange, correlationId, null))
                .flatMap(chain::filter);
    }

    private ServerWebExchange mutateExchange(ServerWebExchange exchange, String correlationId, Authentication auth) {
        ServerHttpRequest.Builder builder = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(GatewaySecurityHeaders.HEADER_USER_EMAIL);
                    headers.remove(GatewaySecurityHeaders.HEADER_USER_ROLES);
                    headers.set(GatewaySecurityHeaders.HEADER_CORRELATION_ID, correlationId);
                    if (auth != null && auth.isAuthenticated() && auth.getName() != null
                            && !"anonymousUser".equals(auth.getName())) {
                        headers.set(GatewaySecurityHeaders.HEADER_USER_EMAIL, auth.getName());
                        String roles = auth.getAuthorities().stream()
                                .map(GrantedAuthority::getAuthority)
                                .collect(Collectors.joining(","));
                        headers.set(GatewaySecurityHeaders.HEADER_USER_ROLES, roles);
                    }
                });

        return exchange.mutate().request(builder.build()).build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
