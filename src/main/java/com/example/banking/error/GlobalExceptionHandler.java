package com.example.banking.error;

import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private final MessageSource messageSource;
  private final Tracer tracer;

  public GlobalExceptionHandler(MessageSource messageSource, Tracer tracer) {
    this.messageSource = messageSource;
    this.tracer = tracer;
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ProblemDetail> handleApi(ApiException ex, HttpServletRequest req, Locale locale) {
    String msg = messageSource.getMessage(ex.getCode(), ex.getArgs(), ex.getMessage(), locale);

    ProblemDetail pd = ProblemDetail.forStatus(ex.getStatus());
    pd.setTitle(ex.getStatus().getReasonPhrase());
    pd.setDetail(msg);
    pd.setInstance(URI.create(req.getRequestURI()));

    pd.setProperty("code", ex.getCode());
    pd.setProperty("args", List.of(ex.getArgs()));
    pd.setProperty("traceId", traceId());

    return ResponseEntity.status(ex.getStatus()).body(pd);
  }

  // @Valid (body DTO)
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleBodyValidation(MethodArgumentNotValidException ex,
                                                           HttpServletRequest req,
                                                           Locale locale) {
    List<Map<String, Object>> errors = ex.getBindingResult().getFieldErrors().stream()
        .map(fe -> Map.<String, Object>of(
            "field", fe.getField(),
            "rejected", fe.getRejectedValue(),
            "message", messageSource.getMessage(fe, locale)
        ))
        .toList();

    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    pd.setTitle("Validation failed");
    pd.setDetail("One or more fields are invalid.");
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty("code", "validation_failed");
    pd.setProperty("errors", errors);
    pd.setProperty("traceId", traceId());

    return ResponseEntity.badRequest().body(pd);
  }

  // @Validated (params/path vars)
  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ProblemDetail> handleParamValidation(ConstraintViolationException ex,
                                                            HttpServletRequest req) {
    List<Map<String, Object>> errors = ex.getConstraintViolations().stream()
        .map(cv -> Map.<String, Object>of(
            "path", cv.getPropertyPath().toString(),
            "rejected", cv.getInvalidValue(),
            "message", cv.getMessage()
        ))
        .toList();

    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    pd.setTitle("Validation failed");
    pd.setDetail("One or more parameters are invalid.");
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty("code", "validation_failed");
    pd.setProperty("errors", errors);
    pd.setProperty("traceId", traceId());

    return ResponseEntity.badRequest().body(pd);
  }

  // Bad JSON, wrong types, etc.
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleBadJson(HttpMessageNotReadableException ex,
                                                    HttpServletRequest req) {
    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    pd.setTitle("Malformed JSON");
    pd.setDetail("Request body is not readable (invalid JSON or wrong types).");
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty("code", "malformed_json");
    pd.setProperty("traceId", traceId());
    return ResponseEntity.badRequest().body(pd);
  }

  // In case unique constraints are hit (e.g., idempotency key)
  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ProblemDetail> handleConstraint(DataIntegrityViolationException ex,
                                                       HttpServletRequest req) {
    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);
    pd.setTitle("Conflict");
    pd.setDetail("Request conflicts with existing data (possible duplicate idempotency key).");
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty("code", "data_conflict");
    pd.setProperty("traceId", traceId());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleUnknown(Exception ex, HttpServletRequest req) {
    ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    pd.setTitle("Internal Server Error");
    pd.setDetail("Something went wrong.");
    pd.setInstance(URI.create(req.getRequestURI()));
    pd.setProperty("code", "internal_error");
    pd.setProperty("traceId", traceId());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(pd);
  }

  private String traceId() {
    var span = tracer.currentSpan();
    return (span != null && span.context() != null) ? span.context().traceId() : "n/a";
  }
}
