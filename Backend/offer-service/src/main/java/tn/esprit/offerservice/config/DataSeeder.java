package tn.esprit.offerservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.repository.OfferRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Données de démonstration, insérées une seule fois si la table est vide. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "offer.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final OfferRepository offerRepository;

    @Override
    public void run(String... args) {
        if (offerRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        offerRepository.saveAll(List.of(
                offer(1L, "Stage Data Scientist", OfferType.INTERNSHIP, "Data Science", "Tunis",
                        List.of("Python", "SQL", "Machine Learning"), "Bac+5", 1000.0, today.plusMonths(2)),
                offer(1L, "Développeur Full Stack Junior", OfferType.JOB, "Développement Web", "Tunis",
                        List.of("Java", "Spring Boot", "Angular"), "Bac+5", 1800.0, today.plusMonths(1)),
                offer(2L, "Stage Business Intelligence", OfferType.INTERNSHIP, "Business Intelligence", "Sfax",
                        List.of("SQL", "Power BI", "SSIS"), "Bac+4", 800.0, today.plusMonths(3)),
                offer(3L, "Ingénieur DevOps", OfferType.JOB, "DevOps", "Nabeul",
                        List.of("Docker", "Linux", "CI/CD"), "Bac+5", 2500.0, today.plusWeeks(3))
        ));
    }

    private Offer offer(Long companyId, String title, OfferType type, String domain, String location,
                        List<String> skills, String educationLevel, Double salary, LocalDate deadline) {
        return Offer.builder()
                .companyId(companyId)
                .title(title)
                .description("Offre de démonstration : " + title)
                .type(type)
                .domain(domain)
                .location(location)
                .requiredSkills(new ArrayList<>(skills))
                .educationLevel(educationLevel)
                .salary(salary)
                .publicationDate(LocalDate.now())
                .deadline(deadline)
                .status(OfferStatus.ACTIVE)
                .build();
    }
}
