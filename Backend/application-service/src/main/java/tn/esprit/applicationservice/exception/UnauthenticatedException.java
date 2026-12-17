package tn.esprit.applicationservice.exception;

/** 401 : aucune identité (token JWT ou en-tête X-User-Id en mode dev). */
public class UnauthenticatedException extends RuntimeException {
    public UnauthenticatedException(String message) {
        super(message);
    }
}
