package tn.esprit.applicationservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.applicationservice.client.CVServiceClient;
import tn.esprit.applicationservice.client.OfferServiceClient;
import tn.esprit.applicationservice.dto.CvDto;
import tn.esprit.applicationservice.dto.OfferDto;
import tn.esprit.applicationservice.entity.OutboxStatus;
import tn.esprit.applicationservice.exception.RemoteResourceNotFoundException;
import tn.esprit.applicationservice.exception.RemoteServiceUnavailableException;
import tn.esprit.applicationservice.repository.ApplicationRepository;
import tn.esprit.applicationservice.repository.OutboxEventRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Scénarios de l'atelier 3 (201, 409, 404, 503) + règles de la doc, en mode dev
 * (identité par en-têtes) avec offer-service et cv-service simulés.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ApplicationRepository applications;
    @Autowired OutboxEventRepository outbox;
    @MockitoBean OfferServiceClient offers;
    @MockitoBean CVServiceClient cvs;

    @BeforeEach
    void setUp() {
        outbox.deleteAll();
        applications.deleteAll();
        when(offers.getOfferById(7L)).thenReturn(new OfferDto(7L, 3L, "Stage Data", "ACTIVE", LocalDate.now().plusDays(10)));
        when(offers.getOfferById(8L)).thenReturn(new OfferDto(8L, 3L, "Stage fermé", "CLOSED", null));
        when(offers.getOfferById(9L)).thenReturn(new OfferDto(9L, 3L, "Expirée", "ACTIVE", LocalDate.now().minusDays(1)));
        when(offers.getOfferById(404L)).thenThrow(new RemoteResourceNotFoundException("Offre introuvable."));
        when(cvs.getCvById(4L)).thenReturn(new CvDto(4L, "4", "CV Data"));
        when(cvs.getCvById(5L)).thenReturn(new CvDto(5L, "99", "CV d'un autre"));
    }

    private ResultActions apply(String student, long offerId, long cvId) throws Exception {
        return mvc.perform(post("/api/applications")
                .header("X-User-Id", student).header("X-User-Roles", "ETUDIANT")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"offerId\":" + offerId + ",\"cvId\":" + cvId + ",\"lettreMotivation\":\"Motivée\"}"));
    }

    private long createdId() {
        return applications.findAll().get(0).getId();
    }

    @Test
    void postuler_201_avec_location_et_contrat_json_de_la_doc() throws Exception {
        apply("4", 7, 4)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/applications/")))
                .andExpect(jsonPath("$.statut").value("PENDING"))
                .andExpect(jsonPath("$.dateCandidature").exists())
                .andExpect(jsonPath("$.lettreMotivation").value("Motivée"))
                .andExpect(jsonPath("$.studentId").value("4"))
                .andExpect(jsonPath("$.companyId").value(3));
        assertThat(outbox.findAll()).extracting("eventType").containsExactly("application.submitted");
    }

    @Test
    void postuler_deux_fois_409() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        apply("4", 7, 4).andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void offre_fermee_ou_expiree_409() throws Exception {
        apply("4", 8, 4).andExpect(status().isConflict());
        apply("4", 9, 4).andExpect(status().isConflict());
    }

    @Test
    void offre_inexistante_404() throws Exception {
        apply("4", 404, 4).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Offre introuvable : 404"));
    }

    @Test
    void cv_d_un_autre_etudiant_403() throws Exception {
        apply("4", 7, 5).andExpect(status().isForbidden());
    }

    @Test
    void service_offre_indisponible_503() throws Exception {
        when(offers.getOfferById(anyLong())).thenThrow(new RemoteServiceUnavailableException("Service offre indisponible, réessayez plus tard."));
        apply("4", 7, 4).andExpect(status().isServiceUnavailable());
    }

    @Test
    void sans_identite_401_et_validation_400() throws Exception {
        mvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON)
                .content("{\"offerId\":7,\"cvId\":4}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/applications").header("X-User-Id", "4")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cvId\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.offerId").exists());
    }

    @Test
    void recruteur_fait_avancer_le_statut_et_publie_application_accepted() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        long id = createdId();
        patchStatus(id, "UNDER_REVIEW", "3").andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("UNDER_REVIEW"));
        patchStatus(id, "ACCEPTED", "3").andExpect(status().isOk());
        patchStatus(id, "REJECTED", "3").andExpect(status().isBadRequest()); // statut final

        assertThat(outbox.findAll()).extracting("eventType").contains("application.accepted");
        assertThat(outbox.findAll()).allMatch(e -> e.getStatus() == OutboxStatus.PENDING);

        mvc.perform(get("/api/applications/" + id + "/history").header("X-User-Id", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].nouveauStatut").value("ACCEPTED"));
    }

    @Test
    void recruteur_d_une_autre_entreprise_403_et_etudiant_ne_change_pas_le_statut() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        long id = createdId();
        patchStatus(id, "UNDER_REVIEW", "42").andExpect(status().isForbidden());
        mvc.perform(patch("/api/applications/" + id + "/status").header("X-User-Id", "4")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"ACCEPTED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void retrait_par_l_etudiant_puis_second_retrait_400() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        long id = createdId();
        mvc.perform(delete("/api/applications/" + id).header("X-User-Id", "5"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/applications/" + id).header("X-User-Id", "4")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"raison\":\"FOUND_ANOTHER_OPPORTUNITY\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/applications/" + id).header("X-User-Id", "4"))
                .andExpect(jsonPath("$.statut").value("WITHDRAWN"))
                .andExpect(jsonPath("$.raisonRetrait").value("FOUND_ANOTHER_OPPORTUNITY"));
        mvc.perform(delete("/api/applications/" + id).header("X-User-Id", "4"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void notes_internes_invisibles_pour_l_etudiant() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        long id = createdId();
        mvc.perform(post("/api/applications/" + id + "/notes")
                        .header("X-User-Id", "rh-1").header("X-User-Roles", "ENTREPRISE").header("X-Company-Id", "3")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contenu\":\"Bon profil\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contenu").value("Bon profil"));
        mvc.perform(get("/api/applications/" + id + "/notes").header("X-User-Id", "4"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/applications/" + id + "/notes")
                        .header("X-User-Id", "rh-1").header("X-User-Roles", "ENTREPRISE").header("X-Company-Id", "3"))
                .andExpect(jsonPath("$[0].auteurId").value("rh-1"));
    }

    @Test
    void listes_mes_candidatures_par_offre_et_admin() throws Exception {
        apply("4", 7, 4).andExpect(status().isCreated());
        mvc.perform(get("/api/applications/me").header("X-User-Id", "4"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/applications/student/4").header("X-User-Id", "5"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/applications/offer/7")
                        .header("X-User-Id", "rh-1").header("X-User-Roles", "ENTREPRISE").header("X-Company-Id", "3"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/applications?statut=PENDING").header("X-User-Id", "root").header("X-User-Roles", "ADMIN"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/applications").header("X-User-Id", "4"))
                .andExpect(status().isForbidden());
    }

    private ResultActions patchStatus(long id, String statut, String companyId) throws Exception {
        return mvc.perform(patch("/api/applications/" + id + "/status")
                .header("X-User-Id", "rh-1").header("X-User-Roles", "ENTREPRISE").header("X-Company-Id", companyId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"" + statut + "\"}"));
    }
}
