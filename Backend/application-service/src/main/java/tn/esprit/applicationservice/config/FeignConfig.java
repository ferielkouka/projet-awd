package tn.esprit.applicationservice.config;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.esprit.applicationservice.exception.RemoteResourceNotFoundException;
import tn.esprit.applicationservice.exception.RemoteServiceUnavailableException;

/**
 * ErrorDecoder personnalisé (bonus de l'atelier 3) : transforme les erreurs HTTP distantes
 * en exceptions métier, avant qu'elles n'atteignent le circuit breaker.
 */
@Configuration
public class FeignConfig {

    @Bean
    public ErrorDecoder errorDecoder() {
        ErrorDecoder defaultDecoder = new ErrorDecoder.Default();
        return (methodKey, response) -> {
            int status = response.status();
            if (status == 404) {
                return new RemoteResourceNotFoundException(label(methodKey) + " introuvable.");
            }
            if (status >= 500) {
                return new RemoteServiceUnavailableException(
                        "Le service " + service(methodKey) + " a répondu " + status + ", réessayez plus tard.");
            }
            return defaultDecoder.decode(methodKey, response);
        };
    }

    private static String label(String methodKey) {
        return methodKey.startsWith("CVServiceClient") ? "CV" : "Offre";
    }

    private static String service(String methodKey) {
        return methodKey.startsWith("CVServiceClient") ? "cv-service" : "offer-service";
    }
}
