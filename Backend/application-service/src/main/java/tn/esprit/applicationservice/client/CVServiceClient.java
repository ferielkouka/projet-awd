package tn.esprit.applicationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.applicationservice.dto.CvDto;

/**
 * Appel synchrone vers cv-service, résolu par son nom Eureka (aucune URL en dur).
 * Protégé par un circuit breaker Resilience4j : voir CvServiceFallbackFactory.
 */
@FeignClient(name = "CV-SERVICE", contextId = "cvServiceClient",
        fallbackFactory = CvServiceFallbackFactory.class)
public interface CVServiceClient {

    @GetMapping("/api/cvs/{id}")
    CvDto getCvById(@PathVariable("id") Long id);
}
