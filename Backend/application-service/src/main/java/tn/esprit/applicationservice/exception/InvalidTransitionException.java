package tn.esprit.applicationservice.exception;

/** 400 : transition de statut non autorisée. */
public class InvalidTransitionException extends RuntimeException {
    public InvalidTransitionException(String message) {
        super(message);
    }
}
