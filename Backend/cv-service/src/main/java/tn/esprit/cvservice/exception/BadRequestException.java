package tn.esprit.cvservice.exception;

/** Donnée manquante selon le contexte de l'appelant : traduite en 400 Bad Request. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
