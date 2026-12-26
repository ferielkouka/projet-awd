package tn.esprit.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

/**
 * MODE DEV UNIQUEMENT (SECURITY_ENABLED=false) : même convention que application-service,
 * en-têtes X-User-Id, X-User-Roles et X-Company-Id. Jamais installé quand Keycloak est actif.
 */
public class DevHeaderAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String userId = request.getHeader("X-User-Id");
        if (StringUtils.hasText(userId)) {
            String roles = request.getHeader("X-User-Roles");
            var authorities = Arrays.stream((roles == null ? "ETUDIANT" : roles).split(","))
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.trim()))
                    .toList();
            var auth = new UsernamePasswordAuthenticationToken(userId.trim(), null, authorities);
            auth.setDetails(CurrentUser.toLong(request.getHeader("X-Company-Id")));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }
}
