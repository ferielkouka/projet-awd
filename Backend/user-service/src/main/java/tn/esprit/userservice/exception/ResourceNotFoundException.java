package tn.esprit.userservice.exception;

/** 404 : ressource introuvable. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
