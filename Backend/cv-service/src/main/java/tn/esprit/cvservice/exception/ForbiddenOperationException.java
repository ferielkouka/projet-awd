package tn.esprit.cvservice.exception;

/** Utilisateur authentifié mais non autorisé sur ce CV : traduit en 403 Forbidden. */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
