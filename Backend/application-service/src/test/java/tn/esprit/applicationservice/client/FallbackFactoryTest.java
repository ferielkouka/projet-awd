package tn.esprit.applicationservice.client;

import feign.RetryableException;
import org.junit.jupiter.api.Test;
import tn.esprit.applicationservice.exception.RemoteResourceNotFoundException;
import tn.esprit.applicationservice.exception.RemoteServiceUnavailableException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class FallbackFactoryTest {

    @Test
    void panne_reseau_devient_503() {
        OfferServiceClient fallback = new OfferServiceFallbackFactory().create(mock(RetryableException.class));
        assertThatThrownBy(() -> fallback.getOfferById(1L))
                .isInstanceOf(RemoteServiceUnavailableException.class)
                .hasMessageContaining("offre");
    }

    @Test
    void un_404_distant_reste_un_404() {
        CVServiceClient fallback = new CvServiceFallbackFactory()
                .create(new RuntimeException(new RemoteResourceNotFoundException("CV introuvable.")));
        assertThatThrownBy(() -> fallback.getCvById(1L)).isInstanceOf(RemoteResourceNotFoundException.class);
    }
}
