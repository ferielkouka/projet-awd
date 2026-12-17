package tn.esprit.applicationservice.exception;

/** 403 : l'appelant n'a pas le droit d'agir sur cette ressource. */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
