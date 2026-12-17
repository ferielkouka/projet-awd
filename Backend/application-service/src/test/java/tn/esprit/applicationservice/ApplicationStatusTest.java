package tn.esprit.applicationservice;

import org.junit.jupiter.api.Test;
import tn.esprit.applicationservice.dto.OfferDto;
import tn.esprit.applicationservice.entity.ApplicationStatus;
import tn.esprit.applicationservice.security.Role;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.esprit.applicationservice.entity.ApplicationStatus.*;

class ApplicationStatusTest {

    @Test
    void transitions_de_la_doc() {
        assertThat(PENDING.canMoveTo(UNDER_REVIEW)).isTrue();
        assertThat(PENDING.canMoveTo(WITHDRAWN)).isTrue();
        assertThat(PENDING.canMoveTo(ACCEPTED)).isFalse();
        assertThat(UNDER_REVIEW.canMoveTo(ACCEPTED)).isTrue();
        assertThat(UNDER_REVIEW.canMoveTo(REJECTED)).isTrue();
        for (ApplicationStatus s : new ApplicationStatus[]{ACCEPTED, REJECTED, WITHDRAWN}) {
            assertThat(s.isFinal()).isTrue();
        }
    }

    @Test
    void offre_ouverte_si_active_et_non_expiree() {
        LocalDate today = LocalDate.of(2026, 12, 17);
        assertThat(new OfferDto(1L, 1L, "t", "ACTIVE", null).isOpen(today)).isTrue();
        assertThat(new OfferDto(1L, 1L, "t", "ACTIVE", today).isOpen(today)).isTrue();
        assertThat(new OfferDto(1L, 1L, "t", "ACTIVE", today.minusDays(1)).isOpen(today)).isFalse();
        assertThat(new OfferDto(1L, 1L, "t", "CLOSED", null).isOpen(today)).isFalse();
    }

    @Test
    void roles_keycloak_normalises() {
        assertThat(Role.parse("student")).contains(Role.ETUDIANT);
        assertThat(Role.parse("ROLE_RECRUITER")).contains(Role.ENTREPRISE);
        assertThat(Role.parse("admin")).contains(Role.ADMIN);
        assertThat(Role.parse("offline_access")).isEmpty();
    }
}
