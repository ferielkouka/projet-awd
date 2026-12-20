package tn.esprit.offerservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Atelier "Securite de MS avec Keycloak" : offer-service est un Resource Server OAuth2.
 * Regles (roles du realm "studhire") :
 * - GET (liste, recherche, detail, offres d'une entreprise) : ouvert a tous, sans token
 *   (l'etudiant consulte les offres, application-service verifie une offre par OpenFeign)
 * - POST / PUT / DELETE : ENTREPRISE ou ADMIN
 *     sans token                      -> 401 Unauthorized
 *     token valide mais mauvais role  -> 403 Forbidden
 * Swagger reste ouvert.
 *
 * studhire.security.enabled=false (variable SECURITY_ENABLED=false) : mode dev sans Keycloak.
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    private static final String ENTREPRISE = "ENTREPRISE";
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
                        // Lecture des offres : publique
                        .requestMatchers(HttpMethod.GET, "/api/offers", "/api/offers/**").permitAll()
                        // Ecritures : reservees a l'entreprise (et a l'admin)
                        .requestMatchers(HttpMethod.POST, "/api/offers", "/api/offers/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/offers/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/offers/**").hasAnyRole(ENTREPRISE, ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/offers/**").hasAnyRole(ENTREPRISE, ADMIN)
                        // Toute autre requete : authentifie
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }
}
