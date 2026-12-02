package com.example.receiptcreationbackend.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ÁFA-kulcsonkénti összesítő sor.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VatSummaryDto {

  private String vatRate;

  private BigDecimal netAmount;

  private BigDecimal vatAmount;

  private BigDecimal grossAmount;
}
