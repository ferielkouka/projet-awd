package tn.esprit.offerservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.offerservice.dto.OfferRequest;
import tn.esprit.offerservice.dto.OfferResponse;
import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.exception.ResourceNotFoundException;
import tn.esprit.offerservice.messaging.OfferPublishedEvent;
import tn.esprit.offerservice.repository.OfferRepository;
import tn.esprit.offerservice.repository.OfferSpecifications;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OfferService {

    private final OfferRepository offerRepository;
    /** Evenement Spring : envoye sur RabbitMQ par OfferEventPublisher, seulement apres le commit. */
    private final ApplicationEventPublisher events;

    public OfferResponse create(OfferRequest request) {
        Offer offer = Offer.builder()
                .companyId(request.companyId())
                .publicationDate(LocalDate.now())
                .status(OfferStatus.ACTIVE)
                .build();
        apply(request, offer);
        Offer saved = offerRepository.save(offer);
        // ai-service ecoute offer.published pour recalculer les recommandations
        events.publishEvent(OfferPublishedEvent.from(saved));
        return OfferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> findVisibleOffers() {
        return offerRepository.findAll(OfferSpecifications.visibleOffers()).stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferResponse findById(Long id) {
        return OfferResponse.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> search(OfferType type, String domain, String location,
                                      String skill, String educationLevel, String keyword) {
        var spec = OfferSpecifications.visibleOffers()
                .and(OfferSpecifications.withFilters(type, domain, location, skill, educationLevel, keyword));
        return offerRepository.findAll(spec).stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> findByCompany(Long companyId) {
        return offerRepository.findByCompanyIdOrderByPublicationDateDesc(companyId).stream()
                .map(OfferResponse::from)
                .toList();
    }

    public OfferResponse update(Long id, OfferRequest request) {
        Offer offer = getOrThrow(id);
        if (!offer.getCompanyId().equals(request.companyId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cette offre appartient à une autre entreprise");
        }
        apply(request, offer);
        return OfferResponse.from(offerRepository.save(offer));
    }

    public OfferResponse close(Long id) {
        Offer offer = getOrThrow(id);
        offer.setStatus(OfferStatus.CLOSED);
        return OfferResponse.from(offerRepository.save(offer));
    }

    public void delete(Long id) {
        Offer offer = getOrThrow(id);
        offerRepository.delete(offer);
    }

    private Offer getOrThrow(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offre introuvable avec l'id " + id));
    }

    /** Copie les champs modifiables de la requête vers l'entité. */
    private void apply(OfferRequest request, Offer offer) {
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setType(request.type());
        offer.setDomain(request.domain());
        offer.setLocation(request.location());
        offer.setEducationLevel(request.educationLevel());
        offer.setSalary(request.salary());
        offer.setDeadline(request.deadline());

        List<String> skills = new ArrayList<>();
        if (request.requiredSkills() != null) {
            request.requiredSkills().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .forEach(skills::add);
        }
        offer.getRequiredSkills().clear();
        offer.getRequiredSkills().addAll(skills);
    }
}
