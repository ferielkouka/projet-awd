package tn.esprit.cvservice.exception;

/** Conflit avec l'état actuel des données : traduit en 409 Conflict. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
