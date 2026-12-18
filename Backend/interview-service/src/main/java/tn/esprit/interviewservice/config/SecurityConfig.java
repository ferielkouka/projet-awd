package tn.esprit.interviewservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tn.esprit.interviewservice.repository.InterviewRepository;

/**
 * Atelier "Securite de MS avec Keycloak" : interview-service est un Resource Server OAuth2.
 * Chaque requete doit porter un JWT Keycloak valide (signature, emetteur, expiration) :
 * - sans token                      -> 401 Unauthorized
 * - token valide mais mauvais role   -> 403 Forbidden
 * Regles (roles du realm "studhire") :
 * - planifier / modifier / changer le statut / supprimer / feedback : ENTREPRISE ou ADMIN
 * - lister tous les entretiens ou ceux d'une candidature : ENTREPRISE ou ADMIN
 * - ETUDIANT : uniquement SES entretiens et leur feedback (studentId = "sub" du token)
 * Swagger et actuator restent ouverts.
 *
 * studhire.security.enabled=false (variable SECURITY_ENABLED=false) : mode dev sans Keycloak.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
            "/actuator/health/**", "/actuator/info"
    };

    private static final String ENTREPRISE = "ENTREPRISE";
    private static final String ETUDIANT = "ETUDIANT";
    private static final String ADMIN = "ADMIN";

    private final InterviewRepository interviewRepository;

    public SecurityConfig(InterviewRepository interviewRepository) {
        this.interviewRepository = interviewRepository;
    }

    @Value("${studhire.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!securityEnabled) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());

        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC).permitAll()
                        // Ecritures : reservees a l'entreprise (et a l'admin)
                        .requestMatchers(HttpMethod.POST, "/api/interviews/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/interviews/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/interviews/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/interviews/**").hasAnyRole(ENTREPRISE, ADMIN)
                        // Listes globales : pas pour un etudiant
                        .requestMatchers(HttpMethod.GET, "/api/interviews", "/api/interviews/application/**")
                        .hasAnyRole(ENTREPRISE, ADMIN)
                        // Un etudiant ne consulte que ses propres entretiens
                        .requestMatchers(HttpMethod.GET, "/api/interviews/student/{studentId}")
                        .access((user, ctx) -> new AuthorizationDecision(isStaff(user.get())
                                || isStudent(user.get(), ctx.getVariables().get("studentId"))))
                        .requestMatchers(HttpMethod.GET, "/api/interviews/{id}", "/api/interviews/{id}/feedback")
                        .access((user, ctx) -> new AuthorizationDecision(isStaff(user.get())
                                || ownsInterview(user.get(), ctx.getVariables().get("id"))))
                        // Toute autre requete : authentifie
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    private static boolean hasRole(Authentication user, String role) {
        return user.isAuthenticated() && user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    private static boolean isStaff(Authentication user) {
        return hasRole(user, ENTREPRISE) || hasRole(user, ADMIN);
    }

    private static boolean isStudent(Authentication user, String studentId) {
        return hasRole(user, ETUDIANT) && user.getName().equals(studentId);
    }

    /** Entretien inexistant ou d'un autre etudiant : refuse (403). */
    private boolean ownsInterview(Authentication user, String id) {
        if (!id.matches("\\d{1,18}")) {
            return false;
        }
        return interviewRepository.findById(Long.valueOf(id))
                .map(i -> isStudent(user, i.getStudentId()))
                .orElse(false);
    }
}
