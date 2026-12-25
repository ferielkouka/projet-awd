package tn.esprit.offerservice.messaging;

import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Evenement "offer.published", publie sur l'exchange studhire.events quand une offre est creee.
 * Consommateur : ai-service (file ai-service.offer-published), qui recalcule les recommandations.
 * Message JSON, par exemple :
 * {"eventType":"offer.published","offerId":5,"companyId":1,"title":"Stage Java","type":"INTERNSHIP", ...}
 */
public record OfferPublishedEvent(
        String eventType,
        Long offerId,
        Long companyId,
        String title,
        OfferType type,
        String domain,
        String location,
        List<String> requiredSkills,
        LocalDate deadline,
        LocalDateTime occurredAt) {

    public static OfferPublishedEvent from(Offer offer) {
        return new OfferPublishedEvent(
                RabbitMQConfig.OFFER_PUBLISHED,
                offer.getId(),
                offer.getCompanyId(),
                offer.getTitle(),
                offer.getType(),
                offer.getDomain(),
                offer.getLocation(),
                offer.getRequiredSkills() == null ? List.of() : new ArrayList<>(offer.getRequiredSkills()),
                offer.getDeadline(),
                LocalDateTime.now());
    }
}
