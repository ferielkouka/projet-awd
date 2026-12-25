package tn.esprit.offerservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.offerservice.dto.OfferRequest;
import tn.esprit.offerservice.dto.OfferResponse;
import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.exception.ResourceNotFoundException;
import tn.esprit.offerservice.messaging.OfferPublishedEvent;
import tn.esprit.offerservice.repository.OfferRepository;
import tn.esprit.offerservice.service.OfferService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regles metier de OfferService (tests unitaires, sans Spring ni base). */
@ExtendWith(MockitoExtension.class)
class OfferServiceTests {

    @Mock OfferRepository repository;
    @Mock ApplicationEventPublisher events;
    @InjectMocks OfferService service;

    private static OfferRequest request(Long companyId) {
        return new OfferRequest(companyId, "  Stage Java  ", " Description ", OfferType.INTERNSHIP,
                "Dev", "Tunis", Arrays.asList(" Java ", "", null, "Spring"), "Bac+5", 900.0,
                LocalDate.now().plusMonths(1));
    }

    private static Offer existing(Long companyId) {
        return Offer.builder().id(5L).companyId(companyId).title("Ancien").description("Ancienne")
                .type(OfferType.JOB).requiredSkills(new ArrayList<>(List.of("PHP")))
                .publicationDate(LocalDate.now().minusDays(3)).status(OfferStatus.ACTIVE).build();
    }

    @Test
    void create_offreActive_dateDuJour_champsNettoyes() {
        when(repository.save(any(Offer.class))).thenAnswer(inv -> inv.getArgument(0));

        OfferResponse created = service.create(request(1L));

        assertThat(created.status()).isEqualTo(OfferStatus.ACTIVE);
        assertThat(created.publicationDate()).isEqualTo(LocalDate.now());
        assertThat(created.title()).isEqualTo("Stage Java");
        assertThat(created.description()).isEqualTo("Description");
        assertThat(created.requiredSkills()).containsExactly("Java", "Spring");
    }

    @Test
    void create_publieOfferPublished() {
        when(repository.save(any(Offer.class))).thenAnswer(inv -> {
            Offer o = inv.getArgument(0);
            o.setId(7L);
            return o;
        });

        service.create(request(1L));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(OfferPublishedEvent.class);
        OfferPublishedEvent event = (OfferPublishedEvent) captor.getValue();
        assertThat(event.eventType()).isEqualTo("offer.published");
        assertThat(event.offerId()).isEqualTo(7L);
        assertThat(event.companyId()).isEqualTo(1L);
        assertThat(event.title()).isEqualTo("Stage Java");
        assertThat(event.requiredSkills()).containsExactly("Java", "Spring");
    }

    @Test
    void findById_inexistant_404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_memeEntreprise_ok() {
        when(repository.findById(5L)).thenReturn(Optional.of(existing(1L)));
        when(repository.save(any(Offer.class))).thenAnswer(inv -> inv.getArgument(0));

        OfferResponse updated = service.update(5L, request(1L));

        assertThat(updated.title()).isEqualTo("Stage Java");
        assertThat(updated.requiredSkills()).containsExactly("Java", "Spring");
        // la date de publication d'origine est conservee
        assertThat(updated.publicationDate()).isEqualTo(LocalDate.now().minusDays(3));
        // une modification ne republie pas l'offre
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void update_autreEntreprise_403() {
        when(repository.findById(5L)).thenReturn(Optional.of(existing(1L)));

        assertThatThrownBy(() -> service.update(5L, request(2L)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
        verify(repository, never()).save(any());
    }

    @Test
    void close_passeEnClosed() {
        when(repository.findById(5L)).thenReturn(Optional.of(existing(1L)));
        when(repository.save(any(Offer.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.close(5L).status()).isEqualTo(OfferStatus.CLOSED);
    }

    @Test
    void delete_inexistant_404_rienSupprime() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(42L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any(Offer.class));
    }
}
