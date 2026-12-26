package tn.esprit.userservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/** Client OpenFeign SYNCHRONE vers cv-service : résolu par Eureka, protégé par un circuit breaker. */
@FeignClient(name = "cv-service", fallbackFactory = CvServiceFallbackFactory.class)
public interface CvServiceClient {

    @GetMapping("/api/cvs/student/{studentId}")
    List<CvDto> findByStudent(@PathVariable("studentId") Long studentId);
}
