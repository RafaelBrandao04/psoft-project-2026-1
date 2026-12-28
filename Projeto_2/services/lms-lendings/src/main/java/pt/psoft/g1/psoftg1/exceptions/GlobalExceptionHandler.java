package pt.psoft.g1.psoftg1.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ValidationException;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.StaleObjectStateException;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ StaleObjectStateException.class, OptimisticLockingFailureException.class,
            ConflictException.class })
    @ResponseStatus(HttpStatus.CONFLICT)
    protected ResponseEntity<Object> handleConflict(final HttpServletRequest request, final Exception ex) {
        log.error("ConflictException {}", request.getRequestURI(), ex);
        final Map<String, String> details = new HashMap<>();
        details.put("message", "Object was updated by another user");
        details.put("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiCallError<>("Conflict", details.entrySet()));
    }

    @ExceptionHandler({ ConstraintViolationException.class, DataIntegrityViolationException.class })
    @ResponseStatus(HttpStatus.CONFLICT)
    protected ResponseEntity<Object> handleDataIntegrityViolation(final HttpServletRequest request,
            final Exception ex) {
        log.error("DataIntegrityViolationException {}", request.getRequestURI(), ex);
        final Map<String, String> details = new HashMap<>();
        details.put("message", "The identity of the object you tried to create is already in use");
        details.put("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiCallError<>("Conflict", details.entrySet()));
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ResponseEntity<ApiCallError<String>> handleServiceUnavailable(final HttpServletRequest request,
            final ServiceUnavailableException ex) {
        log.error("ServiceUnavailableException {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "5")
                .body(new ApiCallError<>("Service unavailable", List.of(ex.getMessage())));
    }

    @ExceptionHandler({ IllegalArgumentException.class, NumberFormatException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    protected ResponseEntity<Object> handleIllegalArgument(final HttpServletRequest request,
            final IllegalArgumentException ex) {
        log.error("BadRequestException {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiCallError<>("Bad Request", List.of(ex.getMessage())));
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<ApiCallError<String>> handleNotFoundException(final HttpServletRequest request,
            final NotFoundException ex) {
        log.error("NotFoundException {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiCallError<>("Not found", List.of(ex.getMessage())));
    }

    @ExceptionHandler(ValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ApiCallError<String>> handleValidationException(final HttpServletRequest request,
            final ValidationException ex) {
        log.error("ValidationException {}", request.getRequestURI(), ex);
        return ResponseEntity.badRequest()
                .body(new ApiCallError<>("Bad Request: Validation Failed", List.of(ex.getMessage())));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<ApiCallError<Map.Entry<String, String>>> handleMethodArgumentTypeMismatchException(
            final HttpServletRequest request, final MethodArgumentTypeMismatchException ex) {
        log.error("MethodArgumentTypeMismatchException {}", request.getRequestURI(), ex);
        final Map<String, String> details = new HashMap<>();
        details.put("paramName", ex.getName());
        details.put("paramValue", Optional.ofNullable(ex.getValue()).map(Object::toString).orElse(""));
        details.put("errorMessage", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(new ApiCallError<>("Method argument type mismatch", details.entrySet()));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        final List<Map<String, String>> details = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(fieldError -> {
            final Map<String, String> detail = new HashMap<>();
            detail.put("objectName", fieldError.getObjectName());
            detail.put("field", fieldError.getField());
            detail.put("rejectedValue", String.valueOf(fieldError.getRejectedValue()));
            detail.put("errorMessage", fieldError.getDefaultMessage());
            details.add(detail);
        });
        return ResponseEntity.badRequest().body(new ApiCallError<>("Method argument validation failed", details));
    }

    /** A lending rule refused the request (limit reached, overdue lending, blocked reader...): 403 as in P1. */
    @ExceptionHandler(LendingForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ResponseEntity<ApiCallError<String>> handleLendingForbidden(final HttpServletRequest request,
            final LendingForbiddenException ex) {
        log.warn("LendingForbiddenException {}: {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiCallError<>("Forbidden", List.of(ex.getMessage())));
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ResponseEntity<ApiCallError<String>> handleAccessDeniedException(final HttpServletRequest request,
            final AccessDeniedException ex) {
        log.error("AccessDeniedException {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiCallError<>("Access denied!", List.of(ex.getMessage())));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApiCallError<T> {
        private String message;
        private Collection<T> details;
    }
}
