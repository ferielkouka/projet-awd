package tn.esprit.interviewservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Atelier "Securite de MS avec Keycloak" : interview-service est un Resource Server OAuth2.
 * Chaque requete doit porter un JWT Keycloak valide (signature, emetteur, expiration) :
 * - sans token                      -> 401 Unauthorized
 * - token valide mais mauvais role   -> 403 Forbidden
 * Regles (roles du realm "studhire") :
 * - planifier / modifier / changer le statut / supprimer / feedback : ENTREPRISE ou ADMIN
 * - consulter les entretiens d'un etudiant : ETUDIANT, ENTREPRISE ou ADMIN
 * - autres lectures : tout utilisateur authentifie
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
                        // Lecture des entretiens d'un etudiant
                        .requestMatchers(HttpMethod.GET, "/api/interviews/student/**").hasAnyRole(ETUDIANT, ENTREPRISE, ADMIN)
                        // Toute autre requete : authentifie
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }
}
