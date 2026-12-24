package tn.esprit.companyservice;

import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::roles);
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(a -> a
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/companies/me").hasRole("ENTREPRISE")
                .requestMatchers(HttpMethod.GET, "/api/companies/*/history").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/companies", "/api/companies/*", "/api/companies/*/verification").permitAll()
                .requestMatchers(HttpMethod.PUT, "/api/companies/*/verification").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/companies").hasRole("ENTREPRISE")
                .requestMatchers(HttpMethod.PUT, "/api/companies/*").hasRole("ENTREPRISE")
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    private static Collection<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> access = jwt.getClaim("realm_access");
        if (access == null || !(access.get("roles") instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r)).toList();
    }
}
