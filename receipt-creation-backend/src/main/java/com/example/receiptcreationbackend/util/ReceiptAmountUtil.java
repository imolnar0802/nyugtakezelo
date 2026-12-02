package com.example.receiptcreationbackend.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

/**
 * Tételösszegek számítása. A frontend csak egységárat, mennyiséget és ÁFA-kulcsot küld, a nettó/ÁFA/bruttó értékeket
 * a backend számolja, így a Számlázz.hu felé mindig konzisztens adat megy.
 *
 * <p>Forintos nyugtánál egész forintra kerekítünk (a Számlázz.hu a bruttót egészként várja), deviza esetén 2 tizedesre.
 */
public final class ReceiptAmountUtil {

  /** ÁFA-kulcsok, amelyek nem százalékot, hanem 0%-os adózási kategóriát jelölnek. */
  public static final Set<String> ZERO_RATE_CODES = Set.of("AAM", "TAM", "EU", "EUK", "MAA", "ÁKK", "TAHK", "TEHK");

  private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

  private ReceiptAmountUtil() {
  }

  /**
   * Kiszámolja egy tétel nettó, ÁFA és bruttó összegét.
   *
   * @param quantity mennyiség
   * @param netUnitPrice nettó egységár
   * @param vatRate ÁFA-kulcs (szám vagy kód)
   * @param currency pénznem
   * @return a számított összegek
   */
  public static Amounts calculate(BigDecimal quantity, BigDecimal netUnitPrice, String vatRate, String currency) {
    int scale = isForint(currency) ? 0 : 2;
    BigDecimal net = quantity.multiply(netUnitPrice).setScale(scale, RoundingMode.HALF_UP);
    BigDecimal vat = net.multiply(rateOf(vatRate)).divide(HUNDRED, scale, RoundingMode.HALF_UP);
    return new Amounts(net, vat, net.add(vat));
  }

  /**
   * Forint-e a pénznem (HUF vagy Ft).
   *
   * @param currency pénznem
   * @return true, ha forint
   */
  public static boolean isForint(String currency) {
    return "HUF".equalsIgnoreCase(currency) || "Ft".equalsIgnoreCase(currency);
  }

  private static BigDecimal rateOf(String vatRate) {
    if (ZERO_RATE_CODES.contains(vatRate)) {
      return BigDecimal.ZERO;
    }
    try {
      return new BigDecimal(vatRate);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Ismeretlen ÁFA-kulcs: " + vatRate, e);
    }
  }

  /**
   * Egy tétel számított összegei.
   *
   * @param net nettó
   * @param vat ÁFA
   * @param gross bruttó
   */
  public record Amounts(BigDecimal net, BigDecimal vat, BigDecimal gross) {
  }
}
