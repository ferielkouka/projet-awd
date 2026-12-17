package tn.esprit.applicationservice.exception;

/** 409 : l'étudiant a déjà postulé à cette offre. */
public class DuplicateApplicationException extends RuntimeException {
    public DuplicateApplicationException(String message) {
        super(message);
    }
}
