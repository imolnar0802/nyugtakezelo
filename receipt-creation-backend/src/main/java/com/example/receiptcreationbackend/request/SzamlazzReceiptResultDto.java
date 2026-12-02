package com.example.receiptcreationbackend.request;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.dto.VatSummaryDto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A sikeres xmlnyugtavalasz feldolgozott tartalma.
 */
@Data
@NoArgsConstructor
public class SzamlazzReceiptResultDto {

  /** Számlázz.hu belső azonosító (alap/id). */
  private Long szamlazzId;

  private String callId;

  private String receiptNumber;

  private String type;

  private boolean reversed;

  private String reversedReceiptNumber;

  private LocalDate issueDate;

  private String paymentMethod;

  private String currency;

  private String exchangeBank;

  private BigDecimal exchangeRate;

  private String comment;

  private boolean testMode;

  private List<ReceiptItemDto> items = new ArrayList<>();

  private List<VatSummaryDto> vatSummaries = new ArrayList<>();

  private BigDecimal netTotal;

  private BigDecimal vatTotal;

  private BigDecimal grossTotal;

  /** Nyugta PDF (csak pdfLetoltes=true esetén). */
  private byte[] pdf;
}
