package tn.esprit.applicationservice.exception;

/** 404 : ressource locale introuvable (candidature). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
