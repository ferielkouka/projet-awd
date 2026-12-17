package tn.esprit.applicationservice.exception;

/** 404 : offre ou CV introuvable chez le service distant. */
public class RemoteResourceNotFoundException extends RuntimeException {
    public RemoteResourceNotFoundException(String message) {
        super(message);
    }
}
