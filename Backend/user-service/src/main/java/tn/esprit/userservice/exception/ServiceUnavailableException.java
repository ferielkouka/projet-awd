package tn.esprit.userservice.exception;

/** 503 : un microservice appelé ne répond pas, ou son circuit breaker est OUVERT. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
