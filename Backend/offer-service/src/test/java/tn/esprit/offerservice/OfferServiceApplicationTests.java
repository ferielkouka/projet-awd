package tn.esprit.offerservice;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Désactivé : ce test démarre tout le contexte et nécessite PostgreSQL (offer_db) et Eureka.
@Disabled("Nécessite PostgreSQL et Eureka en cours d'exécution")
@SpringBootTest
class OfferServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
