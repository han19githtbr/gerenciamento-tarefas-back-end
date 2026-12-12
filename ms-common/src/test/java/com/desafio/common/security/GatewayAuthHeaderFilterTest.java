package com.desafio.common.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayAuthHeaderFilterTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void populatesAuthenticationFromGatewayHeaders() throws Exception {
        GatewayAuthHeaderFilter filter = new GatewayAuthHeaderFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/tarefas");
        request.addHeader(GatewaySecurityHeaders.HEADER_USER_EMAIL, "admin@empresa.com");
        request.addHeader(GatewaySecurityHeaders.HEADER_USER_ROLES, "ROLE_ADMIN,ROLE_USER");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("admin@empresa.com");
        assertThat(auth.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
    }
}
