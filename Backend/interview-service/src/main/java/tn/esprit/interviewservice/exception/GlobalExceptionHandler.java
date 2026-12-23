package tn.esprit.interviewservice.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404 : ressource introuvable
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // 409 : règle métier non respectée
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusiness(BusinessException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    // 409 : conflit (ex. un feedback existe deja pour cet entretien)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    // 400 : données invalides (@NotNull, @Future...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> erreurs.put(e.getField(), e.getDefaultMessage()));
        ResponseEntity<Map<String, Object>> response = build(HttpStatus.BAD_REQUEST, "Données invalides");
        response.getBody().put("erreurs", erreurs);
        return response;
    }

    // ===== Erreurs de l'appel synchrone OpenFeign vers application-service =====
    // Spring choisit le handler le plus spécifique dans la hiérarchie :
    // FeignException.NotFound, DecodeException et RetryableException héritent toutes de FeignException.

    // 404 : la ressource distante n'existe pas
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> handleFeignNotFound(FeignException.NotFound ex) {
        return build(HttpStatus.NOT_FOUND, "Ressource introuvable dans le service distant");
    }

    // 403 : application-service refuse l'accès à cette candidature (ex. offre d'une autre entreprise)
    @ExceptionHandler(FeignException.Forbidden.class)
    public ResponseEntity<Map<String, Object>> handleFeignForbidden(FeignException.Forbidden ex) {
        return build(HttpStatus.FORBIDDEN, "Vous n'avez pas accès à cette candidature");
    }

    // 503 : application-service en panne ou circuit breaker OUVERT
    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleUnavailable(ServiceUnavailableException ex) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    // 502 : le service distant a répondu, mais sa réponse est illisible (contrat JSON incompatible)
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> handleFeignDecode(DecodeException ex) {
        log.error("Réponse illisible d'un service distant : {}", ex.getMessage());
        return build(HttpStatus.BAD_GATEWAY, "Réponse invalide du service distant");
    }

    // 503 : service distant injoignable (timeout, connexion refusée, absent d'Eureka...)
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, Object>> handleFeignRetryable(RetryableException ex) {
        log.error("Service distant injoignable : {}", ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible, réessayez plus tard");
    }

    // 503 : toute autre erreur Feign (5xx distant, 503 du load balancer si aucune instance...)
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeign(FeignException ex) {
        log.error("Erreur lors de l'appel à un service distant (HTTP {}) : {}", ex.status(), ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible, réessayez plus tard");
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}