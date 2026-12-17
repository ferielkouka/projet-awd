package tn.esprit.applicationservice.exception;

/** 409 : offre fermée, archivée ou date limite dépassée. */
public class OfferNotAvailableException extends RuntimeException {
    public OfferNotAvailableException(String message) {
        super(message);
    }
}
