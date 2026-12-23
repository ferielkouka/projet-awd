package tn.esprit.interviewservice.exception;

/** 503 : un microservice appele ne repond pas, ou son circuit breaker est OUVERT. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
