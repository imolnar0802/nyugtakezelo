package com.example.receiptcreationbackend.exception;

/**
 * Üzleti validációs hiba (pl. mezők közötti függőség megsértése), amit a bean validáció nem fed le.
 */
public class ValidationException extends RuntimeException {

  /**
   * Létrehozza a kivételt.
   *
   * @param message hibaüzenet
   */
  public ValidationException(String message) {
    super(message);
  }
}
