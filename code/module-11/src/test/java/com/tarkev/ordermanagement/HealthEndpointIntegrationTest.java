package com.tarkev.ordermanagement;

import com.tarkev.ordermanagement.payment.application.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT,
        properties = "management.server.port=0")
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class HealthEndpointIntegrationTest {

    @LocalServerPort
    int serverPort;
    @LocalManagementPort
    int managementPort;
    @MockitoBean
    PaymentService paymentService;

    @Test
    void healthIsUpWithoutDetails() {
        get(managementPort, "/actuator/health").expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.components").doesNotExist();
    }

    @Test
    void probesNeedNoTokenAndNeverCallTheProvider() {
        get(managementPort, "/actuator/health/liveness")
                .expectStatus().isOk();
        get(managementPort, "/actuator/health/readiness")
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
        verifyNoInteractions(paymentService);
    }

    @Test
    void everythingElseStaysProtected() {
        get(managementPort, "/actuator/health/db")
                .expectStatus().isUnauthorized();
        get(managementPort, "/actuator/env")
                .expectStatus().isUnauthorized();
        get(serverPort, "/actuator/health").expectStatus().isNotFound();
        get(serverPort, "/api/v1/orders").expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.code").isEqualTo("AUTHENTICATION_REQUIRED");
    }

    private static RestTestClient.ResponseSpec get(int port, String path) {
        return RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port).build()
                .get().uri(path).exchange();
    }
}
