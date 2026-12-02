package com.example.receiptcreationbackend.response;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.dto.VatSummaryDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nyugta összes tárolt adata (részletek oldal).
 */
@Data
@NoArgsConstructor
public class ReceiptDetailResponse {

  private Long id;

  private String receiptNumber;

  private Long szamlazzId;

  private String callId;

  private String type;

  private boolean reversed;

  private String reversedReceiptNumber;

  private LocalDate issueDate;

  private String prefix;

  private String paymentMethod;

  private String currency;

  private String exchangeBank;

  private BigDecimal exchangeRate;

  private String comment;

  private boolean testMode;

  private BigDecimal netTotal;

  private BigDecimal vatTotal;

  private BigDecimal grossTotal;

  private List<ReceiptItemDto> items = new ArrayList<>();

  private List<VatSummaryDto> vatSummaries = new ArrayList<>();

  private boolean hasPdf;

  private Instant createdAt;
}
