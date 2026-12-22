package com.jobtrack.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.jobtrack.dto.response.MessageResponseDto;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<MessageResponseDto> response(
            HttpStatus status,
            String message) {

        MessageResponseDto body = new MessageResponseDto();
        body.setMessage(message);

        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<MessageResponseDto> handleResourceNotFound(
            ResourceNotFoundException ex) {

        return response(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<MessageResponseDto> handleEmailAlreadyExists(
            EmailAlreadyExistsException ex) {

        return response(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(CompanyAlreadyExistsException.class)
    public ResponseEntity<MessageResponseDto> handleCompanyAlreadyExists(
            CompanyAlreadyExistsException ex) {

        return response(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MessageResponseDto> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        String errorMessage = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Validation failed");

        return response(HttpStatus.BAD_REQUEST, errorMessage);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<MessageResponseDto> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: " + ex.getName()
        );
    }

    @ExceptionHandler(InvalidResetTokenException.class)
    public ResponseEntity<MessageResponseDto> handleInvalidResetToken(
            InvalidResetTokenException ex) {

        return response(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(LoginTemporarilyLockedException.class)
    public ResponseEntity<MessageResponseDto> handleLoginLocked(
            LoginTemporarilyLockedException ex) {

        return response(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<MessageResponseDto> handleBadCredentials(
            BadCredentialsException ex) {

        return response(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<MessageResponseDto> handleNoResourceFound(
            NoResourceFoundException ex) {

        return response(
                HttpStatus.NOT_FOUND,
                "API endpoint not found"
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<MessageResponseDto> handleAccessDenied(
            AccessDeniedException ex) {

        return response(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource"
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<MessageResponseDto> handleIllegalArgumentException(
            IllegalArgumentException ex) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Invalid request"
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<MessageResponseDto> handleIllegalStateException(
            IllegalStateException ex) {

        return response(
                HttpStatus.CONFLICT,
                "The requested operation cannot be completed"
        );
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<MessageResponseDto> handleInvalidPassword(
            InvalidPasswordException ex) {

        return response(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<MessageResponseDto> handleMaxUploadSizeExceeded(
            MaxUploadSizeExceededException ex) {

        return response(
                HttpStatus.BAD_REQUEST,
                "File size exceeds the maximum allowed limit of 5 MB"
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MessageResponseDto> handleGeneralException(
            Exception ex) {

        logger.error("Unexpected application error", ex);

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );
    }
}