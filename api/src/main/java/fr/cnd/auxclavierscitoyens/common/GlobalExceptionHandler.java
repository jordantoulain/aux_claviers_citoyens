package fr.cnd.auxclavierscitoyens.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.List;

/**
 * Gestionnaire global traduisant les exceptions applicatives en réponses JSON structurées.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Constructeur par défaut.
     */
    public GlobalExceptionHandler() {
    }

    /**
     * Traduit une ressource introuvable en HTTP 404.
     *
     * @param ex      exception levée
     * @param request requête HTTP
     * @return réponse 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, List.of());
    }

    /**
     * Traduit une violation de règle métier en HTTP 400.
     *
     * @param ex      exception levée
     * @param request requête HTTP
     * @return réponse 400
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessRuleException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, List.of());
    }

    /**
     * Traduit un conflit d'unicité ou d'intégrité en HTTP 409.
     *
     * @param ex      exception levée
     * @param request requête HTTP
     * @return réponse 409
     */
    @ExceptionHandler({DuplicateResourceException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(Exception ex, HttpServletRequest request) {
        String message = ex instanceof DuplicateResourceException
                ? ex.getMessage()
                : "Contrainte d'intégrité violée.";
        return build(HttpStatus.CONFLICT, message, request, List.of());
    }

    /**
     * Traduit un échec d'authentification en HTTP 401.
     *
     * @param ex      exception d'authentification
     * @param request requête HTTP
     * @return réponse 401
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuth(AuthenticationException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Identifiants invalides ou session non authentifiée.", request, List.of());
    }

    /**
     * Traduit les erreurs de validation Jakarta en HTTP 400.
     *
     * @param ex      exception de validation
     * @param request requête HTTP
     * @return réponse 400 avec détails par champ
     */
    /**
     * Gère le dépassement du nombre de tentatives autorisées.
     *
     * @param ex      exception levée
     * @param request requête courante
     * @return réponse 429
     */
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ApiErrorResponse> handleTooManyRequests(
            TooManyRequestsException ex, HttpServletRequest request) {
        return build(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), request, List.of());
    }

    /**
     * Gère l'indisponibilité d'un service externe (base de données publique de jeux…).
     *
     * @param ex      exception levée
     * @param request requête courante
     * @return réponse 502
     */
    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalService(
            ExternalServiceException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_GATEWAY, ex.getMessage(), request, List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiErrorResponse.FieldValidationError> details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new ApiErrorResponse.FieldValidationError(err.getField(), err.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Erreur de validation.", request, details);
    }

    /**
     * Traduit les erreurs de validation sur les listes de DTO en HTTP 400.
     *
     * @param ex      exception de validation de méthode
     * @param request requête HTTP
     * @return réponse 400
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodValidation(
            HandlerMethodValidationException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Erreur de validation des éléments fournis.", request, List.of());
    }

    /**
     * Traduit les erreurs de format JSON ou de paramètre en HTTP 400.
     *
     * @param ex      exception de lecture
     * @param request requête HTTP
     * @return réponse 400
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiErrorResponse> handleBadInput(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Format de requête ou paramètre invalide.", request, List.of());
    }

    private ResponseEntity<ApiErrorResponse> build(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            List<ApiErrorResponse.FieldValidationError> details) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                details));
    }
}
