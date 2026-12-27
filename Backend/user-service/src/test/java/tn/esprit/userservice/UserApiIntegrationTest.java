package tn.esprit.userservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.userservice.client.CvDto;
import tn.esprit.userservice.client.CvServiceClient;
import tn.esprit.userservice.exception.ServiceUnavailableException;
import tn.esprit.userservice.repository.UserRepository;
import tn.esprit.userservice.security.KeycloakRoleConverter;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sans PostgreSQL, Eureka, Keycloak ni RabbitMQ : H2 en mémoire et tokens au format Keycloak. */
@SpringBootTest
@AutoConfigureMockMvc
class UserApiIntegrationTest {

    private static final String URL = "/api/users";

    @Autowired MockMvc mvc;
    @Autowired UserRepository repository;
    @MockitoBean CvServiceClient cvClient;
    @MockitoBean RabbitTemplate rabbitTemplate;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private static RequestPostProcessor token(String name, String role) {
        return jwt().jwt(j -> j.subject("sub-" + name)
                        .claim("preferred_username", name)
                        .claim("email", name + "@studhire.tn")
                        .claim("realm_access", Map.of("roles", List.of("offline_access", role))))
                .authorities(new KeycloakRoleConverter());
    }

    private static RequestPostProcessor ines() { return token("ines", "ETUDIANT"); }
    private static RequestPostProcessor recruteur() { return token("recruteur", "ENTREPRISE"); }
    private static RequestPostProcessor admin() { return token("admin", "ADMIN"); }

    private Long register(String name, RequestPostProcessor token) throws Exception {
        mvc.perform(get(URL + "/me").with(token)).andExpect(status().isOk());
        return repository.findByKeycloakId("sub-" + name).orElseThrow().getId();
    }

    @Test
    void sansToken_401() throws Exception {
        mvc.perform(get(URL + "/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSansRoleStudHire_403() throws Exception {
        mvc.perform(get(URL + "/me").with(token("x", "autre"))).andExpect(status().isForbidden());
    }

    @Test
    void premiereConnexion_creeLeProfilUneSeuleFois() throws Exception {
        register("ines", ines());
        mvc.perform(get(URL + "/me").with(ines()))
                .andExpect(jsonPath("$.keycloakId").value("sub-ines"))
                .andExpect(jsonPath("$.role").value("ETUDIANT"));
        mvc.perform(get(URL).with(admin())).andExpect(jsonPath("$.length()").value(1));
        verify(rabbitTemplate, times(1))
                .convertAndSend(eq("studhire.events"), eq("user.registered"), any(Object.class));
    }

    @Test
    void modifierMonProfil() throws Exception {
        mvc.perform(put(URL + "/me").with(ines()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"20123456\",\"university\":\"ESPRIT\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.university").value("ESPRIT"));
        mvc.perform(put(URL + "/me").with(ines()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"abc\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    void consultation_selonLeRole() throws Exception {
        Long inesId = register("ines", ines());
        Long recruteurId = register("recruteur", recruteur());
        mvc.perform(get(URL + "/" + inesId).with(ines())).andExpect(status().isOk());
        mvc.perform(get(URL + "/sub-ines").with(recruteur())).andExpect(status().isOk());
        mvc.perform(get(URL + "/" + recruteurId).with(ines())).andExpect(status().isNotFound());
        mvc.perform(get(URL + "/99999").with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void administration_reserveeALAdmin() throws Exception {
        Long id = register("ines", ines());
        mvc.perform(get(URL).with(ines())).andExpect(status().isForbidden());
        mvc.perform(get(URL + "/stats").with(recruteur())).andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/" + id).with(recruteur())).andExpect(status().isForbidden());
        mvc.perform(get(URL + "/stats").with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.parRole.ETUDIANT").value(1));
        mvc.perform(get(URL).param("role", "ENTREPRISE").with(admin()))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete(URL + "/" + id).with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void compteSuspendu_403() throws Exception {
        Long id = register("ines", ines());
        mvc.perform(patch(URL + "/" + id + "/status").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statut\":\"SUSPENDU\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("SUSPENDU"));
        mvc.perform(get(URL + "/me").with(ines())).andExpect(status().isForbidden());
        verify(rabbitTemplate)
                .convertAndSend(eq("studhire.events"), eq("user.status-changed"), any(Object.class));
    }

    @Test
    void adminNePeutPasSeSuspendre_409() throws Exception {
        Long id = register("admin", admin());
        mvc.perform(patch(URL + "/" + id + "/status").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"SUSPENDU\"}")).andExpect(status().isConflict());
        mvc.perform(patch(URL + "/" + id + "/status").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"INCONNU\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void mesCv_lusDansCvService() throws Exception {
        Long id = register("ines", ines());
        when(cvClient.findByStudent(id)).thenReturn(List.of(new CvDto(7L, "CV Java", null, null)));
        mvc.perform(get(URL + "/me/cvs").with(ines()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("CV Java"));

        doThrow(new ServiceUnavailableException("panne")).when(cvClient).findByStudent(anyLong());
        mvc.perform(get(URL + "/me/cvs").with(ines())).andExpect(status().isServiceUnavailable());
        mvc.perform(get(URL + "/me/cvs").with(recruteur())).andExpect(status().isForbidden());
    }
}
