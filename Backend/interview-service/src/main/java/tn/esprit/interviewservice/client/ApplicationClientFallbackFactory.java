package tn.esprit.interviewservice.client;

import feign.FeignException;
import feign.codec.DecodeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.interviewservice.exception.ServiceUnavailableException;

/**
 * Plan B du circuit breaker (Resilience4j) :
 * - application-service a repondu 4xx ou un JSON illisible : ce n'est pas une panne, on relance l'erreur d'origine
 * - service arrete, timeout, 5xx ou circuit OUVERT : 503 immediat, l'entretien n'est pas cree
 */
@Slf4j
@Component
public class ApplicationClientFallbackFactory implements FallbackFactory<ApplicationClient> {

    @Override
    public ApplicationClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.FeignClientException clientError) {
                throw clientError;
            }
            if (cause instanceof DecodeException decodeError) {
                throw decodeError;
            }
            log.warn("application-service indisponible : {}", cause.toString());
            throw new ServiceUnavailableException("Service candidatures indisponible, réessayez plus tard");
        };
    }
}
