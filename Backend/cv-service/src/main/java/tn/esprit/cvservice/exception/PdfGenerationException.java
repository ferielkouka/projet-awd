package tn.esprit.cvservice.exception;

/** Échec de génération du PDF : traduit en 500 sans exposer les détails techniques. */
public class PdfGenerationException extends RuntimeException {

    public PdfGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
