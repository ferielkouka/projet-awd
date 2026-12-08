package tn.esprit.interviewservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign (communication SYNCHRONE) vers application-service.
 * Aucune URL ni port en dur : "application-service" est résolu via Eureka
 * et l'appel est réparti par Spring Cloud LoadBalancer.
 */
@FeignClient(name = "application-service")
public interface ApplicationClient {

    @GetMapping("/api/applications/{id}")
    ApplicationDto findById(@PathVariable("id") Long id);
}
