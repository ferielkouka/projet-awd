package tn.esprit.cvservice.exception;

/** Ressource introuvable : traduite en 404 Not Found. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException cv(Long id) {
        return new ResourceNotFoundException("Le CV " + id + " est introuvable");
    }
}
