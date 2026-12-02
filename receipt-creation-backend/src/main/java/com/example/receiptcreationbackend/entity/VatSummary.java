package com.example.receiptcreationbackend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ÁFA-kulcsonkénti összesítő sor egy nyugtán.
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VatSummary {

  @Column(nullable = false, length = 16)
  private String vatRate;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal netAmount;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal vatAmount;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal grossAmount;
}
