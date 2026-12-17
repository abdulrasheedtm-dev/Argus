package com.argus.riskengine.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    private static final String STATUS_KEY = "status";
    private static final String ERROR_KEY = "error";
    private static final String MESSAGE_KEY = "message";


    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequestException(BadRequestException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 400);
        errors.put(ERROR_KEY, "Bad Request");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("User sent bad data system works fine: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                             .body(errors);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 400);
        errors.put(ERROR_KEY, "Bad Request");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("User sent bad data system works fine: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                             .body(errors);
    }

    @ExceptionHandler(InternalServerException.class)
    public ResponseEntity<Map<String, Object>> handleInternalServerException(InternalServerException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 500);
        errors.put(ERROR_KEY, "Internal Server Error");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.error("The required service is down: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                             .body(errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 400);
        errors.put(ERROR_KEY, "Malformed JSON");
        errors.put(MESSAGE_KEY, "Invalid Data");
        log.error("Malformed JSON error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                             .body(errors);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleUserAlreadyExistException(UserAlreadyExistsException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 409);
        errors.put(ERROR_KEY, "Conflict");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("User tried to insert an email which already exists: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                             .body(errors);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        Throwable rootCause = ex.getRootCause();
        if (rootCause != null && rootCause instanceof SQLException sqlException) {
            if (sqlException.getErrorCode() == 1062) {
                Map<String, Object> errors = new HashMap<>();
                errors.put(STATUS_KEY, 409);
                errors.put(ERROR_KEY, "Conflict Error");
                errors.put(MESSAGE_KEY, "Conflict Error");
                log.warn("The data is conflicting with exiting data");
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                     .body(errors);
            }
        }
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 500);
        errors.put(ERROR_KEY, "Data Integrity Violation Error ");
        errors.put(MESSAGE_KEY, "Data integrity violation");
        log.error("Data integrity violation exception: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                             .body(errors);
    }

    @ExceptionHandler(InvalidCredentialException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentialException(InvalidCredentialException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 401);
        errors.put(ERROR_KEY, "Unauthorized");
        errors.put(MESSAGE_KEY, "Invalid Credentials");
        log.warn("Authentication failed: {}", ex.getClass()
                                                .getSimpleName());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                             .body(errors);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 400);
        errors.put(ERROR_KEY, "Bad Request");
        String message = ex.getBindingResult()
                           .getFieldErrors()
                           .stream()
                           .map((error) -> error.getField() + ":" + error.getDefaultMessage())
                           .findFirst()
                           .orElse("Request validation failed");
        errors.put(MESSAGE_KEY, message);
        log.warn("Invalid inputs: {}", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                             .body(errors);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 405);
        errors.put(ERROR_KEY, "Incorrect method");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.error("Wrong verb: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                             .body(errors);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUserNotFoundException(UserNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "User Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("User not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }


    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthorizedException(UnauthorizedException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 401);
        errors.put(ERROR_KEY, "Unauthorized");
        errors.put(MESSAGE_KEY, "Invalid or expired credentials");
        log.warn("Unauthorized Exception: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                             .body(errors);
    }


    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleServiceUnavailableException(ServiceUnavailableException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 503);
        errors.put(ERROR_KEY, "Service Unavailable");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.error("The required service is down: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                             .body(errors);
    }

    @ExceptionHandler(RuleNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleRuleNotFoundException(RuleNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "Rule Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Rule not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }

    @ExceptionHandler(AlertNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleAlertNotFoundException(AlertNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "Alert Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Alert not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }

    @ExceptionHandler(CaseNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCaseNotFoundException(CaseNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "Case Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Case not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }

    @ExceptionHandler(DecisionNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleDecisionNotFoundException(DecisionNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "Decision Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Decision not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }

    @ExceptionHandler(EvaluationNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleEvaluationNotFoundException(EvaluationNotFoundException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 404);
        errors.put(ERROR_KEY, "Evaluation Not Found");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Evaluation not found error: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                             .body(errors);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflictException(ConflictException ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 409);
        errors.put(ERROR_KEY, "Conflict");
        errors.put(MESSAGE_KEY, ex.getMessage());
        log.warn("Conflict Error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                             .body(errors);
    }


    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGlobalException(Exception ex) {
        Map<String, Object> errors = new HashMap<>();
        errors.put(STATUS_KEY, 500);
        errors.put(ERROR_KEY, "Internal Server Error");
        errors.put(MESSAGE_KEY, "An unexpected error occurred on our end ");
        log.error("Unexcepted server error occurred: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                             .body(errors);
    }

}

