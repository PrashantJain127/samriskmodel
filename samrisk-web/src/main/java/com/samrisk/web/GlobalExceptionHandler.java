package com.samrisk.web;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import com.samrisk.service.RiskFeatureIncompleteException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_DATE_TIME;

    @ExceptionHandler(RiskFeatureIncompleteException.class)
    public ResponseEntity<Object> handleRiskFeatureIncompleteException(
            RiskFeatureIncompleteException ex, WebRequest request) {
        return buildErrorResponse(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "FEATURE_INCOMPLETE",
                ex.getMessage(),
                "Required risk scoring features are missing. Missing fields: " + ex.getMissingFields());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgumentException(
            IllegalArgumentException ex, WebRequest request) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_INPUT",
                ex.getMessage(),
                request.getDescription(false));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Object> handleIllegalStateException(
            IllegalStateException ex, WebRequest request) {
        return buildErrorResponse(
                HttpStatus.BAD_GATEWAY,
                "INTEGRATION_ERROR",
                ex.getMessage(),
                "Upstream dependency connection failure or configuration mismatch.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleAllExceptions(
            Exception ex, WebRequest request) {
        // Log the actual error internally to prevent losing diagnostic details
        ex.printStackTrace();
        
        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "An unexpected internal error occurred.",
                ex.getClass().getSimpleName() + ": " + ex.getMessage());
    }

    private ResponseEntity<Object> buildErrorResponse(
            HttpStatus status, String errorCode, String message, String details) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().format(ISO_FORMATTER));
        body.put("errorCode", errorCode);
        body.put("message", message);
        body.put("details", details);
        return new ResponseEntity<>(body, status);
    }
}
