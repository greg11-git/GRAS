package com.gras.grasbackend.controller;

import org.springframework.dao.DataIntegrityViolationException;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.server.ResponseStatusException;
import com.gras.grasbackend.service.RoomInvitationService.InvalidInvitationCodeException;
import com.gras.grasbackend.service.SelfRegistrationService.InvalidRegistrationCodeException;
import com.gras.grasbackend.service.GmailRegistrationMailer.MailUnavailableException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials() {
        return error(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("error", "too_many_requests", "message", "Trop de tentatives. Réessayez dans 15 minutes."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied() {
        return error(HttpStatus.FORBIDDEN, "Accès refusé");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation() {
        return error(HttpStatus.BAD_REQUEST, "Les données envoyées sont invalides");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, String>> handleMissingHeader() {
        return error(HttpStatus.BAD_REQUEST, "L'identifiant de la salle est obligatoire");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(InvalidInvitationCodeException.class)
    public ResponseEntity<Map<String, String>> handleInvitationCode() {
        return error(HttpStatus.BAD_REQUEST, "Code invalide. L'invitation sera bloquée après cinq échecs.");
    }

    @ExceptionHandler(InvalidRegistrationCodeException.class)
    public ResponseEntity<Map<String, String>> handleRegistrationCode() {
        return error(HttpStatus.BAD_REQUEST, "Code invalide. Cinq essais au maximum sont autorisés.");
    }

    @ExceptionHandler(MailUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleMailUnavailable() {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "L'envoi du code est indisponible. Réessayez plus tard.");
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ResourceNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException exception) {
        return error(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleConflict(DataIntegrityViolationException exception) {
        return error(HttpStatus.CONFLICT, "Cette opération entre en conflit avec des données existantes");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpectedError() {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue");
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(Map.of("error", status.getReasonPhrase(), "message", message));
    }
}
