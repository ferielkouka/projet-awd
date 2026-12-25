package tn.esprit.offerservice;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Le contexte demarre avec H2 (src/test/resources/application.properties) : ni PostgreSQL, ni Eureka, ni Keycloak.
@SpringBootTest
class OfferServiceApplicationTests {

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    void contextLoads() {
    }

}
