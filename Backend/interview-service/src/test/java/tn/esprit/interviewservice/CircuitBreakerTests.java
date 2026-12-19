package tn.esprit.interviewservice;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.interviewservice.messaging.InterviewProducer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Circuit breaker avec la vraie configuration du service et un faux application-service HTTP. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "file:src/main/resources/application.properties", properties = {
        "spring.datasource.url=jdbc:h2:mem:cb_db", "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false", "studhire.security.enabled=false"})
class CircuitBreakerTests {

    private static final AtomicInteger CALLS = new AtomicInteger();
    private static volatile int responseStatus;
    private static volatile String lastAuthorization;
    private static final HttpServer SERVER = startServer();

    @DynamicPropertySource
    static void url(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.application-service.url",
                () -> "http://localhost:" + SERVER.getAddress().getPort());
    }

    @Autowired MockMvc mvc;
    @Autowired CircuitBreakerRegistry registry;
    @MockitoBean InterviewProducer interviewProducer;

    @BeforeEach
    void reset() {
        registry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        CALLS.set(0);
        responseStatus = 200;
    }

    @AfterAll
    static void stop() {
        SERVER.stop(0);
    }

    @Test
    void appelNormal_201_etTokenTransmis() throws Exception {
        plan().andExpect(status().isCreated());
        assertThat(lastAuthorization).isEqualTo("Bearer jeton-test");
    }

    @Test
    void les404NeSontPasDesPannes() throws Exception {
        responseStatus = 404;
        for (int i = 0; i < 8; i++) {
            plan().andExpect(status().isNotFound());
        }
        assertThat(state()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(CALLS).hasValue(8);
    }

    @Test
    void accesRefuseParApplicationService_403() throws Exception {
        responseStatus = 403;
        plan().andExpect(status().isForbidden());
    }

    @Test
    void panne_503_puisCircuitOuvertSansRappelerLeService() throws Exception {
        responseStatus = 500;
        for (int i = 0; i < 6; i++) {
            plan().andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value("Service candidatures indisponible, réessayez plus tard"));
        }
        assertThat(state()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(CALLS).hasValue(4);   // ouvert au 4e echec : les 2 derniers appels n'ont pas atteint le service
    }

    private ResultActions plan() throws Exception {
        return mvc.perform(post("/api/interviews").header("Authorization", "Bearer jeton-test")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"applicationId":12,"dateHeure":"2099-01-10T10:00:00","type":"PRESENTIEL","lieu":"Esprit"}
                        """));
    }

    private CircuitBreaker.State state() {
        assertThat(registry.getAllCircuitBreakers()).hasSize(1);
        return registry.getAllCircuitBreakers().iterator().next().getState();
    }

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/api/applications/12", exchange -> {
                CALLS.incrementAndGet();
                lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
                byte[] body = "{\"id\":12,\"studentId\":\"etu-1\",\"companyId\":7,\"statut\":\"ACCEPTED\"}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(responseStatus, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
