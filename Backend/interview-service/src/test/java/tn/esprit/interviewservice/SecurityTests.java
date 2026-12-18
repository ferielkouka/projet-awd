package tn.esprit.interviewservice;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.interviewservice.client.ApplicationClient;
import tn.esprit.interviewservice.client.ApplicationDto;
import tn.esprit.interviewservice.entity.Interview;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.entity.InterviewType;
import tn.esprit.interviewservice.messaging.InterviewProducer;
import tn.esprit.interviewservice.repository.InterviewRepository;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Securite : de vrais JWT signes (meme format que Keycloak : claim realm_access.roles), cle de test. */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests {

    private static final KeyPair KEYS = newKeys();
    private static final String BODY = """
            {"applicationId":12,"dateHeure":"2099-01-10T10:00:00","type":"EN_LIGNE","lienVisio":"https://meet.example/x"}
            """;

    @TestConfiguration
    static class TestKeys {
        @Bean
        JwtDecoder jwtDecoder() {
            return NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired InterviewRepository repository;
    @MockitoBean ApplicationClient applicationClient;
    @MockitoBean InterviewProducer interviewProducer;

    private Long interviewId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        interviewId = repository.save(Interview.builder().applicationId(1L).studentId("etu-1").companyId(1L)
                .dateHeure(LocalDateTime.now().plusDays(5)).type(InterviewType.PRESENTIEL).lieu("Esprit")
                .statut(InterviewStatus.PLANIFIE).build()).getId();
        when(applicationClient.findById(12L))
                .thenReturn(new ApplicationDto(12L, 3L, "etu-1", 4L, 7L, null, "ACCEPTED"));
        when(applicationClient.findById(13L))
                .thenReturn(new ApplicationDto(13L, 3L, "etu-1", 4L, 7L, null, "PENDING"));
    }

    @Test
    void sansToken_401() throws Exception {
        mvc.perform(get("/api/interviews")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/interviews").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSigneParUneAutreCle_401() throws Exception {
        mvc.perform(get("/api/interviews").header("Authorization", token(newKeys(), "x", "ADMIN")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void etudiant_nePeutPasPlanifier_403() throws Exception {
        mvc.perform(post("/api/interviews").header("Authorization", token(KEYS, "etu-1", "ETUDIANT"))
                .contentType(MediaType.APPLICATION_JSON).content(BODY)).andExpect(status().isForbidden());
    }

    @Test
    void entreprise_planifie_201() throws Exception {
        mvc.perform(post("/api/interviews").header("Authorization", token(KEYS, "rec-1", "ENTREPRISE"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIE"))
                .andExpect(jsonPath("$.studentId").value("etu-1"))
                .andExpect(jsonPath("$.companyId").value(7));
        verify(interviewProducer).envoyerEntretienPlanifie(any());
    }

    @Test
    void candidatureNonAcceptee_409() throws Exception {
        mvc.perform(post("/api/interviews").header("Authorization", token(KEYS, "rec-1", "ENTREPRISE"))
                .contentType(MediaType.APPLICATION_JSON).content(BODY.replace("12", "13")))
                .andExpect(status().isConflict());
    }

    @Test
    void etudiant_neVoitQueSesEntretiens() throws Exception {
        String moi = token(KEYS, "etu-1", "ETUDIANT");
        String autre = token(KEYS, "etu-2", "ETUDIANT");
        mvc.perform(get("/api/interviews/student/etu-1").header("Authorization", moi)).andExpect(status().isOk());
        mvc.perform(get("/api/interviews/" + interviewId).header("Authorization", moi)).andExpect(status().isOk());
        mvc.perform(get("/api/interviews/student/etu-1").header("Authorization", autre)).andExpect(status().isForbidden());
        mvc.perform(get("/api/interviews/" + interviewId).header("Authorization", autre)).andExpect(status().isForbidden());
        mvc.perform(get("/api/interviews/" + interviewId + "/feedback").header("Authorization", autre))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/interviews").header("Authorization", moi)).andExpect(status().isForbidden());
    }

    private static String token(KeyPair keys, String sub, String role) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), new JWTClaimsSet.Builder()
                .subject(sub).expirationTime(new Date(System.currentTimeMillis() + 60_000))
                .claim("realm_access", Map.of("roles", List.of(role))).build());
        jwt.sign(new RSASSASigner(keys.getPrivate()));
        return "Bearer " + jwt.serialize();
    }

    private static KeyPair newKeys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
