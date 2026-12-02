package com.example.receiptcreationbackend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * Nyugta tétel.
 */
@Entity
@Table(name = "receipt_item")
@Getter
@Setter
public class ReceiptItem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal quantity;

  @Column(nullable = false, length = 32)
  private String unit;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal netUnitPrice;

  @Column(nullable = false, length = 16)
  private String vatRate;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal netAmount;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal vatAmount;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal grossAmount;
}
