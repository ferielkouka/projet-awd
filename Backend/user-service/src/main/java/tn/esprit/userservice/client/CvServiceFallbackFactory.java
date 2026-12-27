package tn.esprit.userservice.client;

import feign.FeignException;
import feign.codec.DecodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.userservice.exception.ServiceUnavailableException;

/** Plan B du circuit breaker : une erreur 4xx ou un JSON illisible est relancé, une panne devient un 503. */
@Component
public class CvServiceFallbackFactory implements FallbackFactory<CvServiceClient> {

    private static final Logger log = LoggerFactory.getLogger(CvServiceFallbackFactory.class);

    @Override
    public CvServiceClient create(Throwable cause) {
        return studentId -> {
            if (cause instanceof FeignException.FeignClientException clientError) {
                throw clientError;
            }
            if (cause instanceof DecodeException decodeError) {
                throw decodeError;
            }
            log.warn("cv-service indisponible : {}", cause.toString());
            throw new ServiceUnavailableException("Service CV indisponible, réessayez plus tard");
        };
    }
}
