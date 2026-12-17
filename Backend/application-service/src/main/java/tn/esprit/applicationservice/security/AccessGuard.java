package tn.esprit.applicationservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.applicationservice.entity.Application;
import tn.esprit.applicationservice.exception.ForbiddenOperationException;

import java.util.Objects;
import java.util.Optional;

/**
 * Règles d'accès de la doc (section 6) :
 * ETUDIANT : ses propres candidatures ; ENTREPRISE : candidatures de ses offres ; ADMIN : tout.
 * Le lien recruteur -> entreprise vient du claim "companyId" du token (mapper Keycloak).
 * Si ce claim est absent, un recruteur n'est pas restreint à une entreprise (limite documentée).
 */
@Component
public class AccessGuard {

    private final CurrentUserProvider users;
    private final boolean securityEnabled;

    public AccessGuard(CurrentUserProvider users,
                       @Value("${studhire.security.enabled:true}") boolean securityEnabled) {
        this.users = users;
        this.securityEnabled = securityEnabled;
    }

    public CurrentUser requireStudent() {
        CurrentUser u = users.require();
        if (!u.isStudent()) {
            throw new ForbiddenOperationException("Seul un étudiant peut déposer une candidature.");
        }
        return u;
    }

    public CurrentUser requireCompanyOrAdmin() {
        CurrentUser u = users.require();
        if (!u.isCompany() && !u.isAdmin()) {
            throw new ForbiddenOperationException("Réservé aux recruteurs et aux administrateurs.");
        }
        return u;
    }

    public CurrentUser requireAdmin() {
        CurrentUser u = users.require();
        if (!u.isAdmin()) {
            throw new ForbiddenOperationException("Réservé aux administrateurs.");
        }
        return u;
    }

    /** Lecture d'une candidature : l'étudiant auteur, le recruteur de l'offre ou un admin. */
    public void checkCanRead(Application a) {
        Optional<CurrentUser> maybe = users.find();
        if (maybe.isEmpty() && !securityEnabled) {
            return; // mode dev : appels inter-services sans identité (ex. interview-service)
        }
        CurrentUser u = maybe.orElseGet(users::require);
        if (u.isAdmin() || isAuthor(u, a) || isCompanyOwner(u, a.getCompanyId())) {
            return;
        }
        throw new ForbiddenOperationException("Vous n'avez pas accès à cette candidature.");
    }

    /** Actions recruteur (statut, notes) : recruteur propriétaire de l'offre ou admin. */
    public CurrentUser checkCanManage(Application a) {
        CurrentUser u = requireCompanyOrAdmin();
        if (u.isAdmin() || isCompanyOwner(u, a.getCompanyId())) {
            return u;
        }
        throw new ForbiddenOperationException("Cette candidature ne concerne pas une offre de votre entreprise.");
    }

    /** Recruteur qui consulte les candidatures d'une offre (companyId de l'offre). */
    public CurrentUser checkCanManageOffer(Long offerCompanyId) {
        CurrentUser u = requireCompanyOrAdmin();
        if (u.isAdmin() || isCompanyOwner(u, offerCompanyId)) {
            return u;
        }
        throw new ForbiddenOperationException("Cette offre n'appartient pas à votre entreprise.");
    }

    /** Retrait : uniquement l'étudiant auteur (ou un admin). */
    public CurrentUser checkCanWithdraw(Application a) {
        CurrentUser u = users.require();
        if (u.isAdmin() || isAuthor(u, a)) {
            return u;
        }
        throw new ForbiddenOperationException("Seul l'étudiant auteur peut retirer sa candidature.");
    }

    /** Liste des candidatures d'un étudiant : lui-même ou un admin. */
    public void checkCanListStudent(String studentId) {
        CurrentUser u = users.require();
        if (!u.isAdmin() && !Objects.equals(u.id(), studentId)) {
            throw new ForbiddenOperationException("Vous ne pouvez consulter que vos propres candidatures.");
        }
    }

    public boolean isAuthor(CurrentUser u, Application a) {
        return u.isStudent() && Objects.equals(u.id(), a.getStudentId());
    }

    private boolean isCompanyOwner(CurrentUser u, Long companyId) {
        return u.isCompany() && (u.companyId() == null || Objects.equals(u.companyId(), companyId));
    }
}
