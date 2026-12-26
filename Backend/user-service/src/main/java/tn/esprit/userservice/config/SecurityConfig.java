package tn.esprit.userservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tn.esprit.userservice.security.DevHeaderAuthenticationFilter;
import tn.esprit.userservice.security.KeycloakRoleConverter;

/**
 * Resource Server OAuth2 : sans token valide -> 401, mauvais rôle -> 403.
 * Les rôles sont vérifiés par @PreAuthorize dans le contrôleur.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
            "/actuator/health/**", "/actuator/info", "/error"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           @Value("${studhire.security.enabled:true}") boolean securityEnabled)
            throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC).permitAll()
                        .anyRequest().authenticated());

        if (securityEnabled) {
            JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
            converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
            http.oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        } else {
            http.addFilterBefore(new DevHeaderAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}
