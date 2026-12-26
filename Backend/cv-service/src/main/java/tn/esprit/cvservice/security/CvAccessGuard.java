package tn.esprit.cvservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.exception.BadRequestException;
import tn.esprit.cvservice.exception.ForbiddenOperationException;

/**
 * Règles d'accès aux CV, une fois le token validé et le rôle contrôlé par SecurityConfig :
 * <ul>
 *   <li>ETUDIANT : uniquement ses propres CV (studentId = claim « sub » du token)</li>
 *   <li>ENTREPRISE : lecture et téléchargement, jamais d'écriture</li>
 *   <li>ADMIN : tout</li>
 * </ul>
 * En mode dev (studhire.security.enabled=false), aucune règle n'est appliquée.
 */
@Component
public class CvAccessGuard {

    private final boolean securityEnabled;

    public CvAccessGuard(@Value("${studhire.security.enabled:true}") boolean securityEnabled) {
        this.securityEnabled = securityEnabled;
    }

    /** Propriétaire du CV à créer : l'étudiant du token, ou le studentId fourni par un ADMIN. */
    public String resolveOwner(String requestedStudentId) {
        if (!securityEnabled || hasRole("ADMIN")) {
            if (requestedStudentId == null) {
                throw new BadRequestException("studentId est obligatoire");
            }
            return requestedStudentId;
        }
        if (requestedStudentId != null && !requestedStudentId.equals(currentUserId())) {
            throw new ForbiddenOperationException("Vous ne pouvez créer un CV que pour vous-même");
        }
        return currentUserId();
    }

    /** Filtre à appliquer à une liste : un étudiant ne voit que ses CV (null = tous les CV). */
    public String resolveListFilter(String requestedStudentId) {
        if (!securityEnabled || canReadAll()) {
            return requestedStudentId;
        }
        if (requestedStudentId != null && !requestedStudentId.equals(currentUserId())) {
            throw new ForbiddenOperationException("Vous ne pouvez consulter que vos propres CV");
        }
        return currentUserId();
    }

    public void checkCanRead(Cv cv) {
        if (securityEnabled && !canReadAll() && !isOwner(cv)) {
            throw new ForbiddenOperationException("Vous n'avez pas accès à ce CV");
        }
    }

    public void checkCanWrite(Cv cv) {
        if (securityEnabled && !hasRole("ADMIN") && !isOwner(cv)) {
            throw new ForbiddenOperationException("Vous ne pouvez modifier que vos propres CV");
        }
    }

    private boolean canReadAll() {
        return hasRole("ADMIN") || hasRole("ENTREPRISE");
    }

    private boolean isOwner(Cv cv) {
        return hasRole("ETUDIANT") && cv.getStudentId().equals(currentUserId());
    }

    /** Claim « sub » du JWT : l'UUID Keycloak de l'utilisateur. */
    private String currentUserId() {
        return authentication().getName();
    }

    private boolean hasRole(String role) {
        return authentication().getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
