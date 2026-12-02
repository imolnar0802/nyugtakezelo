package com.example.receiptcreationbackend.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nyugta tétel adatai számított összegekkel.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptItemDto {

  private String name;

  private BigDecimal quantity;

  private String unit;

  private BigDecimal netUnitPrice;

  private String vatRate;

  private BigDecimal netAmount;

  private BigDecimal vatAmount;

  private BigDecimal grossAmount;
}
