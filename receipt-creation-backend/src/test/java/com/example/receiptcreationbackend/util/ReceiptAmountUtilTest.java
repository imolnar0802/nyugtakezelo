package com.example.receiptcreationbackend.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ReceiptAmountUtilTest {

  @Test
  void roundsForintToWholeNumbers() {
    ReceiptAmountUtil.Amounts a = ReceiptAmountUtil.calculate(new BigDecimal("1.5"), new BigDecimal("690"), "5", "HUF");

    assertThat(a.net()).isEqualByComparingTo("1035");
    assertThat(a.vat()).isEqualByComparingTo("52");
    assertThat(a.gross()).isEqualByComparingTo("1087");
    assertThat(a.gross().scale()).isZero();
  }

  @Test
  void usesTwoDecimalsForForeignCurrency() {
    ReceiptAmountUtil.Amounts a = ReceiptAmountUtil.calculate(new BigDecimal("3"), new BigDecimal("1.99"), "27", "EUR");

    assertThat(a.net()).isEqualByComparingTo("5.97");
    assertThat(a.vat()).isEqualByComparingTo("1.61");
    assertThat(a.gross()).isEqualByComparingTo("7.58");
  }

  @Test
  void treatsVatCodesAsZeroRate() {
    ReceiptAmountUtil.Amounts a = ReceiptAmountUtil.calculate(BigDecimal.ONE, new BigDecimal("50"), "AAM", "HUF");

    assertThat(a.vat()).isEqualByComparingTo(BigDecimal.ZERO);
    assertThat(a.gross()).isEqualByComparingTo("50");
  }
}
