package com.example.receiptcreationbackend.exception;

import com.example.receiptcreationbackend.util.SzamlazzConstants;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Globális kivételkezelő: egységes RFC 9457 (ProblemDetail) hibaválaszok minden controllerre.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  /**
   * Nem várt hibák: a Spring MVC saját hibái (pl. 404, 405) a saját státuszukkal, minden más 500-zal.
   *
   * @param ex a kivétel
   * @return a hibaválasz
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleGlobalException(Exception ex) {
    if (ex instanceof ErrorResponse errorResponse) {
      return ResponseEntity.status(errorResponse.getStatusCode()).body(errorResponse.getBody());
    }
    log.error("Nem várt hiba", ex);
    return ResponseEntity.internalServerError()
        .body(ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Váratlan hiba történt"));
  }

  /**
   * A kért nyugta nem létezik.
   *
   * @param ex a kivétel
   * @return 404-es hibaválasz
   */
  @ExceptionHandler(ReceiptNotFoundException.class)
  public ResponseEntity<ProblemDetail> handleNotFound(ReceiptNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage()));
  }

  /**
   * Üzleti validációs hiba.
   *
   * @param ex a kivétel
   * @return 400-as hibaválasz
   */
  @ExceptionHandler(ValidationException.class)
  public ResponseEntity<ProblemDetail> handleValidationException(ValidationException ex) {
    return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage()));
  }

  /**
   * Bean validációs hibák mezőnként.
   *
   * @param ex a kivétel
   * @return 400-as hibaválasz az {@code errors} mezőben a mezőnkénti hibaüzenetekkel
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
    Map<String, String> errors = new LinkedHashMap<>();
    for (FieldError error : ex.getBindingResult().getFieldErrors()) {
      errors.putIfAbsent(error.getField(), error.getDefaultMessage());
    }
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Érvénytelen kérés");
    problem.setProperty("errors", errors);
    return ResponseEntity.badRequest().body(problem);
  }

  /**
   * Nem értelmezhető kérés törzs (pl. hibás JSON).
   *
   * @param ex a kivétel
   * @return 400-as hibaválasz
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex) {
    return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "A kérés törzse nem értelmezhető"));
  }

  /**
   * Egyediségi ütközés a DB-ben (nyugtaszám vagy hívásazonosító).
   *
   * @param ex a kivétel
   * @return 409-es hibaválasz
   */
  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ProblemDetail> handleConflict(DataIntegrityViolationException ex) {
    log.warn("Adatbázis ütközés: {}", ex.getMostSpecificCause().getMessage());
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A nyugta már létezik (ütköző nyugtaszám vagy hívásazonosító)"));
  }

  /**
   * Számlázz.hu hiba: üzleti hiba 422 (ismételt hívásazonosító 409), kommunikációs hiba 502.
   *
   * @param ex a kivétel
   * @return a hibaválasz
   */
  @ExceptionHandler(SzamlazzApiException.class)
  public ResponseEntity<ProblemDetail> handleSzamlazzException(SzamlazzApiException ex) {
    ProblemDetail problem;
    if (ex.isBusinessError()) {
      log.warn("Számlázz.hu hiba {}: {}", ex.getErrorCode(), ex.getMessage());
      HttpStatus status = ex.getErrorCode() == SzamlazzConstants.ERROR_DUPLICATE_CALL_ID ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_CONTENT;
      problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
      problem.setTitle("Számlázz.hu hiba");
      problem.setProperty("szamlazzErrorCode", ex.getErrorCode());
    } else {
      log.error("Számlázz.hu kommunikációs hiba", ex);
      problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
      problem.setTitle("Számlázz.hu nem elérhető");
    }
    return ResponseEntity.status(problem.getStatus()).body(problem);
  }
}
