package com.example.receiptcreationbackend.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Új nyugta létrehozási kérés.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateReceiptRequest {

  @Schema(description = "Idempotencia kulcs (hivasAzonosito); ha üres, a backend generál egyet", example = "4f1c2e1a-8a3b-4d7e-9f00-1b2c3d4e5f60")
  @Size(max = 64)
  @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "csak betű, szám, kötőjel és aláhúzás lehet")
  private String callId;

  @Schema(description = "Nyugtaszám előtag (max. 5 karakter, csak nagybetű és szám)", example = "PRBNY")
  @NotBlank
  @Pattern(regexp = "^[A-Z0-9]{1,5}$", message = "legfeljebb 5 karakter, csak nagybetű és szám lehet")
  private String prefix;

  @Schema(description = "Fizetési mód", example = "készpénz")
  @NotBlank
  @Size(max = 64)
  private String paymentMethod;

  @Schema(description = "Pénznem", example = "HUF")
  @NotBlank
  @Size(max = 8)
  private String currency;

  @Schema(description = "Devizabank (nem forintos nyugtánál kötelező)", example = "MNB")
  @Size(max = 64)
  private String exchangeBank;

  @Schema(description = "Devizaárfolyam (nem forintos nyugtánál kötelező)", example = "395.12")
  @DecimalMin(value = "0", inclusive = false)
  private BigDecimal exchangeRate;

  @Size(max = 1000)
  private String comment;

  @NotEmpty(message = "legalább egy tétel kötelező")
  @Valid
  private List<CreateReceiptItemRequest> items;
}
