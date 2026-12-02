package com.example.receiptcreationbackend.exception;

import lombok.Getter;

/**
 * Számlázz.hu hívás hibája.
 *
 * <p>{@code errorCode != null}: a Számlázz.hu üzleti hibát adott vissza (sikeres=false, hibakod, hibauzenet).
 * {@code errorCode == null}: kommunikációs vagy feldolgozási hiba.
 */
@Getter
public class SzamlazzApiException extends RuntimeException {

  private final Integer errorCode;

  /**
   * Üzleti hiba (a Számlázz.hu hibakóddal válaszolt).
   *
   * @param errorCode Számlázz.hu hibakód
   * @param message Számlázz.hu hibaüzenet
   */
  public SzamlazzApiException(Integer errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  /**
   * Kommunikációs vagy feldolgozási hiba.
   *
   * @param message hibaüzenet
   * @param cause kiváltó ok (lehet null)
   */
  public SzamlazzApiException(String message, Throwable cause) {
    super(message, cause);
    this.errorCode = null;
  }

  /**
   * Üzleti hiba-e (van Számlázz.hu hibakód).
   *
   * @return true, ha üzleti hiba
   */
  public boolean isBusinessError() {
    return errorCode != null;
  }
}
