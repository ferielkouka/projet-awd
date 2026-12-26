package tn.esprit.userservice.exception;

/** 409 : règle métier non respectée. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
