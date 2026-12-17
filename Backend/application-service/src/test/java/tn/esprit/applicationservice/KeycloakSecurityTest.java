package tn.esprit.applicationservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.applicationservice.client.CVServiceClient;
import tn.esprit.applicationservice.client.OfferServiceClient;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sécurité Keycloak activée : sans token -> 401, Swagger ouvert, en-têtes de dev ignorés. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "studhire.security.enabled=true")
class KeycloakSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean OfferServiceClient offers;
    @MockitoBean CVServiceClient cvs;

    @Test
    void sans_token_401() throws Exception {
        mvc.perform(get("/api/applications/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void en_tetes_de_dev_ignores_quand_keycloak_actif() throws Exception {
        mvc.perform(get("/api/applications/me").header("X-User-Id", "4").header("X-User-Roles", "ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swagger_reste_public() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void token_etudiant_accepte() throws Exception {
        mvc.perform(get("/api/applications/me")
                        .with(jwt().jwt(j -> j.subject("uuid-etudiant"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))))
                .andExpect(status().isOk());
    }

    @Test
    void token_etudiant_refuse_sur_liste_admin() throws Exception {
        mvc.perform(get("/api/applications")
                        .with(jwt().jwt(j -> j.subject("uuid-etudiant"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))))
                .andExpect(status().isForbidden());
    }
}
