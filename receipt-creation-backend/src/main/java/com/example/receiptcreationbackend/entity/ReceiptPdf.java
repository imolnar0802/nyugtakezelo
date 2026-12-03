package com.example.receiptcreationbackend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Egy nyugta PDF-je külön táblában, hogy a lista és a részletek lekérdezése ne töltse be.
 */
@Entity
@Table(name = "receipt_pdf")
@Getter
@Setter
@NoArgsConstructor
public class ReceiptPdf {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Lob
  @Column(nullable = false)
  private byte[] content;

  /**
   * Létrehozza a PDF-et.
   *
   * @param content a PDF bájtjai
   */
  public ReceiptPdf(byte[] content) {
    this.content = content;
  }
}
