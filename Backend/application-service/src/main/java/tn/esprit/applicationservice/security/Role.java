package tn.esprit.applicationservice.security;

import java.util.Locale;
import java.util.Optional;

/**
 * Rôles métier (doc application-service, section Sécurité).
 * Les rôles Keycloak sont normalisés : STUDENT/ETUDIANT, COMPANY/RECRUITER/ENTREPRISE, ADMIN.
 */
public enum Role {
    ETUDIANT,
    ENTREPRISE,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }

    public static Optional<Role> parse(String raw) {
        if (raw == null) return Optional.empty();
        String r = raw.trim().toUpperCase(Locale.ROOT);
        if (r.startsWith("ROLE_")) r = r.substring(5);
        return switch (r) {
            case "ETUDIANT", "STUDENT", "CANDIDAT", "CANDIDATE", "USER" -> Optional.of(ETUDIANT);
            case "ENTREPRISE", "COMPANY", "RECRUITER", "RECRUTEUR" -> Optional.of(ENTREPRISE);
            case "ADMIN" -> Optional.of(ADMIN);
            default -> Optional.empty();
        };
    }
}
