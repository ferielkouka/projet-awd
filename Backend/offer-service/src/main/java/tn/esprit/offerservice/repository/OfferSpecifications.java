package tn.esprit.offerservice.repository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Critères dynamiques pour la recherche d'offres. */
public final class OfferSpecifications {

    private OfferSpecifications() {
    }

    /** Offres visibles du public : statut ACTIVE et date limite non dépassée. */
    public static Specification<Offer> visibleOffers() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("status"), OfferStatus.ACTIVE),
                cb.or(
                        cb.isNull(root.get("deadline")),
                        cb.greaterThanOrEqualTo(root.<LocalDate>get("deadline"), LocalDate.now())
                )
        );
    }

    /** Filtres de recherche ; un paramètre null ou vide est ignoré. */
    public static Specification<Offer> withFilters(OfferType type,
                                                   String domain,
                                                   String location,
                                                   String skill,
                                                   String educationLevel,
                                                   String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (hasText(domain)) {
                predicates.add(cb.like(cb.lower(root.<String>get("domain")), like(domain)));
            }
            if (hasText(location)) {
                predicates.add(cb.like(cb.lower(root.<String>get("location")), like(location)));
            }
            if (hasText(educationLevel)) {
                predicates.add(cb.like(cb.lower(root.<String>get("educationLevel")), like(educationLevel)));
            }
            if (hasText(skill)) {
                Join<Offer, String> skills = root.join("requiredSkills", JoinType.LEFT);
                predicates.add(cb.like(cb.lower(skills), like(skill)));
                if (query != null) {
                    query.distinct(true);
                }
            }
            if (hasText(keyword)) {
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), like(keyword)),
                        cb.like(cb.lower(root.<String>get("description")), like(keyword))
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String like(String value) {
        return "%" + value.trim().toLowerCase() + "%";
    }
}
