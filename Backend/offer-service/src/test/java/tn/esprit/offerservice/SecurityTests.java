package tn.esprit.offerservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.offerservice.config.KeycloakRoleConverter;
import tn.esprit.offerservice.entity.Offer;
import tn.esprit.offerservice.entity.OfferStatus;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.repository.OfferRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Securite Keycloak de offer-service, avec une base H2 :
 * GET ouvert a tous ; POST / PUT / DELETE -> 401 sans token, 403 pour ETUDIANT, OK pour ENTREPRISE / ADMIN.
 * Les tokens portent le claim Keycloak "realm_access.roles", lu par le vrai KeycloakRoleConverter.
 */
@SpringBootTest
class SecurityTests {

    private static final String BODY = """
            {"companyId":1,"title":"Stage Java","description":"Stage Spring Boot de 6 mois",
             "type":"INTERNSHIP","domain":"Developpement","location":"Tunis",
             "requiredSkills":["Java","Spring"],"educationLevel":"Bac+5","salary":900,"deadline":"2099-12-31"}
            """;

    @Autowired WebApplicationContext context;
    @Autowired OfferRepository repository;
    /** Pas de Keycloak pendant les tests : un token "brut" est refuse par ce decodeur. */
    @MockitoBean JwtDecoder jwtDecoder;
    /** Pas de RabbitMQ pendant les tests : on verifie seulement que l'evenement est envoye. */
    @MockitoBean RabbitTemplate rabbitTemplate;

    private MockMvc mvc;
    private Long offerId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        repository.deleteAll();
        offerId = repository.save(Offer.builder().companyId(1L).title("Developpeur Java")
                .description("Poste Java Spring").type(OfferType.JOB).location("Tunis")
                .requiredSkills(new ArrayList<>(List.of("Java"))).publicationDate(LocalDate.now())
                .deadline(LocalDate.now().plusMonths(1)).status(OfferStatus.ACTIVE).build()).getId();
    }

    private static JwtRequestPostProcessor role(String role) {
        return jwt().jwt(j -> j.subject("user-" + role).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRoleConverter());
    }

    // ---------- Lecture : ouverte a tous ----------

    @Test
    void lecture_sansToken_200() throws Exception {
        mvc.perform(get("/api/offers")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/offers/" + offerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Developpeur Java"));
        mvc.perform(get("/api/offers/search").param("keyword", "java")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/offers/company/1")).andExpect(status().isOk());
    }

    @Test
    void swagger_sansToken_200() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    // ---------- Ecritures sans token : 401 ----------

    @Test
    void ecritures_sansToken_401() throws Exception {
        mvc.perform(post("/api/offers").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/offers/" + offerId).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/offers/" + offerId + "/close")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/offers/" + offerId)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalide_401() throws Exception {
        when(jwtDecoder.decode(anyString())).thenThrow(new BadJwtException("signature invalide"));
        mvc.perform(post("/api/offers").header("Authorization", "Bearer faux.token.jwt")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Ecritures avec le role ETUDIANT : 403 ----------

    @Test
    void etudiant_nePeutPasEcrire_403() throws Exception {
        mvc.perform(post("/api/offers").with(role("ETUDIANT")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/offers/" + offerId).with(role("ETUDIANT"))
                .contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
        mvc.perform(put("/api/offers/" + offerId + "/close").with(role("ETUDIANT"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/offers/" + offerId).with(role("ETUDIANT"))).andExpect(status().isForbidden());
        // refuse : aucune offre creee, donc aucun evenement
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void tokenSansRole_403() throws Exception {
        mvc.perform(delete("/api/offers/" + offerId).with(jwt().authorities(new KeycloakRoleConverter())))
                .andExpect(status().isForbidden());
    }

    // ---------- Ecritures avec ENTREPRISE / ADMIN ----------

    @Test
    void entreprise_publie_201() throws Exception {
        mvc.perform(post("/api/offers").with(role("ENTREPRISE")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.title").value("Stage Java"));
        // apres le commit, offer.published part sur l'exchange studhire.events
        verify(rabbitTemplate).convertAndSend(eq("studhire.events"), eq("offer.published"), any(Object.class));
    }

    @Test
    void admin_publie_201() throws Exception {
        mvc.perform(post("/api/offers").with(role("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void entreprise_modifie_cloture_supprime() throws Exception {
        mvc.perform(put("/api/offers/" + offerId).with(role("ENTREPRISE"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Stage Java"));
        mvc.perform(put("/api/offers/" + offerId + "/close").with(role("ENTREPRISE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        mvc.perform(delete("/api/offers/" + offerId).with(role("ENTREPRISE"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/offers/" + offerId)).andExpect(status().isNotFound());
    }

    @Test
    void entreprise_donneesInvalides_400() throws Exception {
        mvc.perform(post("/api/offers").with(role("ENTREPRISE")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
