package com.example.receiptcreationbackend.request;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Az xmlnyugtacreate XML tartalma (a Számlázz.hu felé küldött adatok, számított tételösszegekkel).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SzamlazzReceiptRequestDto {

  private String callId;

  private String prefix;

  private String paymentMethod;

  private String currency;

  private String exchangeBank;

  private BigDecimal exchangeRate;

  private String comment;

  private List<ReceiptItemDto> items = new ArrayList<>();
}
