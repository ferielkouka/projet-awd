package tn.esprit.applicationservice.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Toutes les erreurs au format Problem Details (RFC 9457, application/problem+json),
 * comme cv-service. Jamais de stack trace ni de SQL dans la réponse : seulement dans les logs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ResourceNotFoundException.class, RemoteResourceNotFoundException.class})
    public ResponseEntity<ProblemDetail> notFound(RuntimeException ex, HttpServletRequest req) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
    }

    /** Filet de sécurité si un 404 distant n'est pas passé par l'ErrorDecoder. */
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<ProblemDetail> feignNotFound(FeignException.NotFound ex, HttpServletRequest req) {
        return respond(HttpStatus.NOT_FOUND, "Ressource distante introuvable (offre ou CV).", req, null);
    }

    @ExceptionHandler(InvalidTransitionException.class)
    public ResponseEntity<ProblemDetail> invalidTransition(InvalidTransitionException ex, HttpServletRequest req) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), req, null);
    }

    @ExceptionHandler({DuplicateApplicationException.class, OfferNotAvailableException.class})
    public ResponseEntity<ProblemDetail> conflict(RuntimeException ex, HttpServletRequest req) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), req, null);
    }

    /** Deux POST simultanés : la contrainte d'unicité (studentId, offerId) bloque le second. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Contrainte violée sur {} : {}", req.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return respond(HttpStatus.CONFLICT, "Vous avez déjà postulé à cette offre.", req, null);
    }

    @ExceptionHandler(UnauthenticatedException.class)
    public ResponseEntity<ProblemDetail> unauthenticated(UnauthenticatedException ex, HttpServletRequest req) {
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage(), req, null);
    }

    @ExceptionHandler({ForbiddenOperationException.class, AccessDeniedException.class})
    public ResponseEntity<ProblemDetail> forbidden(RuntimeException ex, HttpServletRequest req) {
        String msg = ex instanceof ForbiddenOperationException ? ex.getMessage() : "Accès refusé.";
        return respond(HttpStatus.FORBIDDEN, msg, req, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        return respond(HttpStatus.BAD_REQUEST, "Les données envoyées sont invalides.", req, errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> unreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return respond(HttpStatus.BAD_REQUEST,
                "Corps de requête illisible : JSON mal formé ou valeur d'énumération inconnue.", req, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> typeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return respond(HttpStatus.BAD_REQUEST,
                "Le paramètre '" + ex.getName() + "' a une valeur invalide.", req, null);
    }

    /** JSON du service distant illisible pour notre DTO -> 502. */
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<ProblemDetail> decode(DecodeException ex, HttpServletRequest req) {
        log.error("Réponse distante illisible : {}", ex.getMessage());
        return respond(HttpStatus.BAD_GATEWAY, "Réponse illisible du service distant.", req, null);
    }

    /** Service arrêté, absent d'Eureka ou circuit ouvert -> 503. */
    @ExceptionHandler({RemoteServiceUnavailableException.class, FeignException.class})
    public ResponseEntity<ProblemDetail> unavailable(RuntimeException ex, HttpServletRequest req) {
        String msg = ex instanceof RemoteServiceUnavailableException
                ? ex.getMessage() : "Service distant indisponible, réessayez plus tard.";
        return respond(HttpStatus.SERVICE_UNAVAILABLE, msg, req, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> any(Exception ex, HttpServletRequest req) {
        if (ex instanceof ErrorResponse er) { // 404 d'URL inconnue, 405, 415... : on garde leur statut
            ProblemDetail body = er.getBody();
            body.setInstance(URI.create(req.getRequestURI()));
            return ResponseEntity.status(er.getStatusCode()).headers(er.getHeaders()).body(body);
        }
        log.error("Erreur inattendue sur {}", req.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", req, null);
    }

    private ResponseEntity<ProblemDetail> respond(HttpStatus status, String detail,
                                                  HttpServletRequest req, Map<String, String> errors) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(status.getReasonPhrase());
        pd.setInstance(URI.create(req.getRequestURI()));
        if (errors != null && !errors.isEmpty()) {
            pd.setProperty("errors", errors);
        }
        return ResponseEntity.status(status).body(pd);
    }
}
