package com.example.receiptcreationbackend.exception;

/**
 * A kért nyugta nem található.
 */
public class ReceiptNotFoundException extends RuntimeException {

  /**
   * Létrehozza a kivételt.
   *
   * @param id a keresett nyugta azonosítója
   */
  public ReceiptNotFoundException(Long id) {
    super("Nem található nyugta: " + id);
  }
}
