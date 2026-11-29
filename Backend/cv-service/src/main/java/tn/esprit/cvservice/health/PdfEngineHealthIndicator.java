package tn.esprit.cvservice.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import tn.esprit.cvservice.service.PdfService;

/**
 * Indicateur de santé métier (chapitre 4) : vérifie que le moteur PDF fonctionne.
 * Visible sous /actuator/health (composant « pdfEngine »). Si le moteur est DOWN,
 * Eureka passe l'instance DOWN (eureka.client.healthcheck.enabled=true).
 */
@Component
public class PdfEngineHealthIndicator implements HealthIndicator {

    private final PdfService pdfService;

    public PdfEngineHealthIndicator(PdfService pdfService) {
        this.pdfService = pdfService;
    }

    @Override
    public Health health() {
        try {
            byte[] pdf = pdfService.probe();
            if (pdf.length > 0) {
                return Health.up().withDetail("engine", "OpenPDF").withDetail("probeBytes", pdf.length).build();
            }
            return Health.down().withDetail("engine", "OpenPDF").withDetail("reason", "PDF vide").build();
        } catch (Exception e) {
            return Health.down().withDetail("engine", "OpenPDF").withDetail("error", e.getClass().getSimpleName()).build();
        }
    }
}
