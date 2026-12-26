package tn.esprit.cvservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tn.esprit.cvservice.security.KeycloakRoleConverter;
import tn.esprit.cvservice.security.SecurityProblemHandler;

/**
 * cv-service est un Resource Server OAuth2 : chaque requête /api/cvs porte un JWT Keycloak
 * (signature, émetteur et expiration vérifiés). Un CV contient des données personnelles :
 * aucune lecture n'est publique.
 * <ul>
 *   <li>GET : ETUDIANT (ses CV), ENTREPRISE, ADMIN</li>
 *   <li>POST / PUT / PATCH / DELETE : ETUDIANT (ses CV), ADMIN</li>
 * </ul>
 * La règle « ses CV » est vérifiée dans CvAccessGuard. Swagger et /actuator/health restent publics.
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml",
            "/actuator/health", "/actuator/health/**", "/actuator/info"
    };

    private static final String ETUDIANT = "ETUDIANT";
    private static final String ENTREPRISE = "ENTREPRISE";
    private static final String ADMIN = "ADMIN";

    @Value("${studhire.security.enabled:true}")
    private boolean securityEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, SecurityProblemHandler problemHandler) throws Exception {
        // API sans état, authentifiée par en-tête Authorization : pas de cookie, donc pas de CSRF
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
                        .requestMatchers(HttpMethod.GET, "/api/cvs", "/api/cvs/**").hasAnyRole(ETUDIANT, ENTREPRISE, ADMIN)
                        .requestMatchers("/api/cvs", "/api/cvs/**").hasAnyRole(ETUDIANT, ADMIN)
                        .requestMatchers("/actuator/**").hasRole(ADMIN)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter))
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(problemHandler)
                        .accessDeniedHandler(problemHandler));
        return http.build();
    }
}
