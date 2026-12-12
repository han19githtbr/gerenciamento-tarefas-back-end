package com.desafio.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class GatewayApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void healthEndpointIsPublic() {
        webTestClient.get().uri("/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.service").isEqualTo("ms-gateway");
    }

    @Test
    void adminEndpointRejectsUnauthenticatedRequests() {
        webTestClient.get().uri("/admin/dashboard")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @WithMockUser(roles = "USER")
    void adminEndpointRejectsNonAdminRole() {
        webTestClient.get().uri("/admin/dashboard")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminDashboardAggregatesWithResilientFallbackWhenDownstreamOffline() {
        webTestClient.get().uri("/admin/dashboard")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalPessoas").isEqualTo(0)
                .jsonPath("$.totalTarefas").isEqualTo(0)
                .jsonPath("$.totalDepartamentos").isEqualTo(0);
    }
}
