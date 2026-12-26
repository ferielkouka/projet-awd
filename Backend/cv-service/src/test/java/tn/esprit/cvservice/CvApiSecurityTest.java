package tn.esprit.cvservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.messaging.CvEvent;
import tn.esprit.cvservice.repository.CvRepository;
import tn.esprit.cvservice.security.KeycloakRoleConverter;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API complète (contrôleur, service, H2) avec la sécurité active.
 * Les tokens simulés portent le claim Keycloak realm_access.roles, lu par le vrai KeycloakRoleConverter.
 */
@SpringBootTest
class CvApiSecurityTest {

    private static final String INES = "4d2441b7-2427-4002-9682-ef413c9978e7";
    private static final String AUTRE = "11111111-2222-3333-4444-555555555555";
    private static final String BODY = "{\"title\":\"CV Java\",\"skills\":[{\"skillName\":\"Java\",\"level\":\"ADVANCED\"}]}";

    @Autowired WebApplicationContext context;
    @Autowired CvRepository repository;
    @MockitoBean JwtDecoder jwtDecoder;
    @MockitoBean RabbitTemplate rabbitTemplate;

    private MockMvc mvc;
    private Long cvInes;
    private Long cvAutre;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        repository.deleteAll();
        cvInes = save(INES);
        cvAutre = save(AUTRE);
    }

    private Long save(String studentId) {
        Cv cv = new Cv();
        cv.setStudentId(studentId);
        cv.setTitle("CV Data");
        return repository.save(cv).getId();
    }

    private static JwtRequestPostProcessor user(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub).claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRoleConverter());
    }

    private static JwtRequestPostProcessor ines() {
        return user(INES, "ETUDIANT");
    }

    private static JwtRequestPostProcessor recruteur() {
        return user("recruteur", "ENTREPRISE");
    }

    private static JwtRequestPostProcessor admin() {
        return user("admin", "ADMIN");
    }

    // ---------- 401 ----------

    @Test
    void sansToken_401_auFormatProblemDetails() throws Exception {
        mvc.perform(get("/api/cvs/" + cvInes))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/cvs")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cvs/" + cvInes + "/download")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/cvs").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/cvs/" + cvInes)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalide_401() throws Exception {
        when(jwtDecoder.decode(anyString())).thenThrow(new BadJwtException("signature invalide"));
        mvc.perform(get("/api/cvs").header("Authorization", "Bearer faux.token.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void swaggerEtHealth_publics_metricsReserveAdmin() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearer-jwt.scheme").value("bearer"));
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").with(ines())).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").with(admin())).andExpect(status().isOk());
    }

    // ---------- ETUDIANT ----------

    @Test
    void etudiant_cree_sonCv_studentIdLuDansLeToken() throws Exception {
        mvc.perform(post("/api/cvs").with(ines()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.studentId").value(INES))
                .andExpect(jsonPath("$.skills[0].skillName").value("Java"));
        verify(rabbitTemplate).convertAndSend(eq("studhire.events"), eq("cv.created"),
                (Object) argThat(e -> e instanceof CvEvent c && INES.equals(c.studentId())));
    }

    @Test
    void etudiant_creePourUnAutre_403() throws Exception {
        mvc.perform(post("/api/cvs").with(ines()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + AUTRE + "\",\"title\":\"CV\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void etudiant_listeUniquementSesCv() throws Exception {
        mvc.perform(get("/api/cvs").with(ines())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(INES));
        // Appel du front pour « Postuler » : l'UUID Keycloak dans l'URL
        mvc.perform(get("/api/cvs/student/" + INES).with(ines())).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(cvInes));
        mvc.perform(get("/api/cvs/student/" + AUTRE).with(ines())).andExpect(status().isForbidden());
        mvc.perform(get("/api/cvs").param("studentId", AUTRE).with(ines())).andExpect(status().isForbidden());
    }

    @Test
    void etudiant_nAccedePasAuCvDUnAutre_403() throws Exception {
        String url = "/api/cvs/" + cvAutre;
        mvc.perform(get(url).with(ines())).andExpect(status().isForbidden());
        mvc.perform(get(url + "/download").with(ines())).andExpect(status().isForbidden());
        mvc.perform(put(url).with(ines()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(patch(url).with(ines()).contentType(MediaType.APPLICATION_JSON).content("{\"summary\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete(url).with(ines())).andExpect(status().isForbidden());
    }

    @Test
    void etudiant_modifie_telecharge_supprime_sonCv() throws Exception {
        String url = "/api/cvs/" + cvInes;
        mvc.perform(patch(url).with(ines()).contentType(MediaType.APPLICATION_JSON).content("{\"summary\":\"Nouveau\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.summary").value("Nouveau"));
        mvc.perform(put(url).with(ines()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("CV Java"));
        mvc.perform(get(url + "/download").with(ines())).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(delete(url).with(ines())).andExpect(status().isNoContent());
        mvc.perform(get(url).with(ines())).andExpect(status().isNotFound());
        verify(rabbitTemplate).convertAndSend(eq("studhire.events"), eq("cv.deleted"), any(Object.class));
    }

    @Test
    void studentIdMalForme_400() throws Exception {
        mvc.perform(post("/api/cvs").with(ines()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"a b\",\"title\":\"CV\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.studentId").exists());
    }

    // ---------- ENTREPRISE ----------

    @Test
    void recruteur_litEtTelecharge_maisNEcritPas() throws Exception {
        mvc.perform(get("/api/cvs").with(recruteur())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/cvs/" + cvInes).with(recruteur())).andExpect(status().isOk());
        mvc.perform(get("/api/cvs/" + cvInes + "/download").with(recruteur())).andExpect(status().isOk());
        mvc.perform(post("/api/cvs").with(recruteur()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(delete("/api/cvs/" + cvInes).with(recruteur())).andExpect(status().isForbidden());
    }

    // ---------- ADMIN ----------

    @Test
    void admin_doitPreciserStudentId() throws Exception {
        mvc.perform(post("/api/cvs").with(admin()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/cvs").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"" + INES + "\",\"title\":\"CV admin\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.studentId").value(INES));
        mvc.perform(delete("/api/cvs/" + cvAutre).with(admin())).andExpect(status().isNoContent());
    }

    // ---------- Token sans rôle métier, RabbitMQ en panne ----------

    @Test
    void tokenSansRole_403() throws Exception {
        mvc.perform(get("/api/cvs").with(jwt().authorities(new KeycloakRoleConverter())))
                .andExpect(status().isForbidden());
    }

    @Test
    void rabbitMqArrete_leCvEstQuandMemeCree() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("refusé")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        mvc.perform(post("/api/cvs").with(ines()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }
}
