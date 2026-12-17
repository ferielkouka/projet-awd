package tn.esprit.applicationservice.exception;

/** 503 : offer-service ou cv-service indisponible (circuit ouvert, absent d'Eureka...). */
public class RemoteServiceUnavailableException extends RuntimeException {
    public RemoteServiceUnavailableException(String message) {
        super(message);
    }
}
