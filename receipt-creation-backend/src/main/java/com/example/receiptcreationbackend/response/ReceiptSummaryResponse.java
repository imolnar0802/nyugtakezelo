package com.example.receiptcreationbackend.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nyugta lista elem.
 */
@Data
@NoArgsConstructor
public class ReceiptSummaryResponse {

  private Long id;

  private String receiptNumber;

  private LocalDate issueDate;

  private BigDecimal netTotal;

  private BigDecimal grossTotal;

  private String currency;
}
