package com.example.receiptcreationbackend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Egy Számlázz.hu-n létrehozott (vagy induláskor betöltött teszt) nyugta saját DB-beli másolata.
 */
@Entity
@Table(name = "receipt")
@Getter
@Setter
public class Receipt {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Számlázz.hu nyugtaszám (alap/nyugtaszam). */
  @Column(nullable = false, unique = true, length = 64)
  private String receiptNumber;

  /** Számlázz.hu belső azonosító (alap/id); teszt adatnál null. */
  private Long szamlazzId;

  /** Idempotencia kulcs (fejlec/hivasAzonosito). */
  @Column(unique = true, length = 64)
  private String callId;

  /** NY = nyugta, SN = sztornó nyugta. */
  @Column(length = 4)
  private String type;

  private boolean reversed;

  private String reversedReceiptNumber;

  @Column(nullable = false)
  private LocalDate issueDate;

  @Column(nullable = false, length = 32)
  private String prefix;

  @Column(nullable = false, length = 64)
  private String paymentMethod;

  @Column(nullable = false, length = 8)
  private String currency;

  private String exchangeBank;

  @Column(precision = 19, scale = 4)
  private BigDecimal exchangeRate;

  @Column(length = 1000)
  private String comment;

  /** A Számlázz.hu fiók teszt módban van-e (alap/teszt), vagy lokális teszt adat. */
  private boolean testMode;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal netTotal;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal vatTotal;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal grossTotal;

  @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
  @JoinColumn(name = "receipt_id", nullable = false)
  @OrderColumn(name = "line_no")
  private List<ReceiptItem> items = new ArrayList<>();

  /** ÁFA-kulcsonkénti összesítő (osszegek/afakulcsossz). */
  @ElementCollection
  @CollectionTable(name = "receipt_vat_summary")
  @OrderColumn(name = "line_no")
  private List<VatSummary> vatSummaries = new ArrayList<>();

  /** Nyugta PDF, ha pdfLetoltes=true volt a híváskor; külön táblában, lustán töltve. */
  @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
  @JoinColumn(name = "pdf_id")
  private ReceiptPdf pdfDocument;

  private boolean hasPdf;

  @Column(nullable = false)
  private Instant createdAt;
}
