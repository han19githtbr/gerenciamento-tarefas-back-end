package com.desafio.common.security;

/**
 * Headers HTTP propagados pelo API Gateway para os microservicos downstream.
 */
public final class GatewaySecurityHeaders {

    private GatewaySecurityHeaders() {
    }

    public static final String HEADER_USER_EMAIL = "X-User-Email";
    public static final String HEADER_USER_ROLES = "X-User-Roles";
    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
}
