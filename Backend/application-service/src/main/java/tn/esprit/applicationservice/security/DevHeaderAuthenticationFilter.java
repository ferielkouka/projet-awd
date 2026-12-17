package tn.esprit.applicationservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * MODE DEV UNIQUEMENT (studhire.security.enabled=false) : permet de tester sans Keycloak.
 * L'identité est lue dans les en-têtes X-User-Id, X-User-Roles (ex. ETUDIANT) et X-Company-Id.
 * Jamais actif quand la sécurité Keycloak est activée.
 */
public class DevHeaderAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String userId = request.getHeader("X-User-Id");
        if (StringUtils.hasText(userId)) {
            String rolesHeader = request.getHeader("X-User-Roles");
            List<SimpleGrantedAuthority> authorities = Arrays.stream(
                            (rolesHeader == null ? "ETUDIANT" : rolesHeader).split(","))
                    .map(Role::parse)
                    .flatMap(java.util.Optional::stream)
                    .map(r -> new SimpleGrantedAuthority(r.authority()))
                    .toList();
            var auth = new UsernamePasswordAuthenticationToken(userId.trim(), null, authorities);
            auth.setDetails(CurrentUserProvider.toLong(request.getHeader("X-Company-Id")));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
