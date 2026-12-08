package tn.esprit.cvservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Point d'entrée du microservice CV.
 * Le service s'enregistre dans Eureka sous le nom logique « cv-service ».
 */
@SpringBootApplication
@EnableDiscoveryClient
public class CvServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CvServiceApplication.class, args);
    }

}
