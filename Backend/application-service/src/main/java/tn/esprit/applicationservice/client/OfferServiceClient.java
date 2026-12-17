package tn.esprit.applicationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.applicationservice.dto.OfferDto;

/**
 * Appel synchrone vers offer-service, résolu par son nom Eureka (aucune URL en dur).
 * Protégé par un circuit breaker Resilience4j : voir OfferServiceFallbackFactory.
 */
@FeignClient(name = "OFFER-SERVICE", contextId = "offerServiceClient",
        fallbackFactory = OfferServiceFallbackFactory.class)
public interface OfferServiceClient {

    @GetMapping("/api/offers/{id}")
    OfferDto getOfferById(@PathVariable("id") Long id);
}
