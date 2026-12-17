package tn.esprit.applicationservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.applicationservice.dto.CvDto;

@Component
public class CvServiceFallbackFactory implements FallbackFactory<CVServiceClient> {

    private static final Logger log = LoggerFactory.getLogger(CvServiceFallbackFactory.class);

    @Override
    public CVServiceClient create(Throwable cause) {
        return id -> {
            log.warn("Fallback cv-service pour le CV {} : {}", id, cause.toString());
            throw RemoteFailures.translate(cause, "CV");
        };
    }
}
