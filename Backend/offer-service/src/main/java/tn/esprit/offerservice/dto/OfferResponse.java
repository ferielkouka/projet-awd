package tn.esprit.offerservice.dto;

import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public record OfferResponse(
        Long id,
        Long companyId,
        String title,
        String description,
        OfferType type,
        String domain,
        String location,
        List<String> requiredSkills,
        String educationLevel,
        Double salary,
        LocalDate publicationDate,
        LocalDate deadline,
        OfferStatus status
) {

    public static OfferResponse from(Offer offer) {
        return new OfferResponse(
                offer.getId(),
                offer.getCompanyId(),
                offer.getTitle(),
                offer.getDescription(),
                offer.getType(),
                offer.getDomain(),
                offer.getLocation(),
                offer.getRequiredSkills() == null ? List.of() : new ArrayList<>(offer.getRequiredSkills()),
                offer.getEducationLevel(),
                offer.getSalary(),
                offer.getPublicationDate(),
                offer.getDeadline(),
                offer.getStatus()
        );
    }
}
