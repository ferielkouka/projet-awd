package tn.esprit.interviewservice.exception;

/** 409 Conflict : la ressource existe deja (ex. un feedback existe deja pour cet entretien). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
