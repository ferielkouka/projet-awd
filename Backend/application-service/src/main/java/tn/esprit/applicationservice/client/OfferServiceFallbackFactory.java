package tn.esprit.applicationservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.applicationservice.dto.OfferDto;

@Component
public class OfferServiceFallbackFactory implements FallbackFactory<OfferServiceClient> {

    private static final Logger log = LoggerFactory.getLogger(OfferServiceFallbackFactory.class);

    @Override
    public OfferServiceClient create(Throwable cause) {
        return id -> {
            log.warn("Fallback offer-service pour l'offre {} : {}", id, cause.toString());
            throw RemoteFailures.translate(cause, "offre");
        };
    }
}

