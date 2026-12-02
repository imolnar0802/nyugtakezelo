package com.example.receiptcreationbackend.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Új nyugta egy tétele. Az összegeket (nettó, ÁFA, bruttó) a backend számolja.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateReceiptItemRequest {

  @Schema(example = "Kávé")
  @NotBlank
  @Size(max = 255)
  private String name;

  @Schema(example = "2")
  @NotNull
  @DecimalMin(value = "0", inclusive = false)
  @Digits(integer = 12, fraction = 4)
  private BigDecimal quantity;

  @Schema(example = "db")
  @NotBlank
  @Size(max = 32)
  private String unit;

  @Schema(example = "500")
  @NotNull
  @DecimalMin(value = "0")
  @Digits(integer = 15, fraction = 4)
  private BigDecimal netUnitPrice;

  @Schema(description = "ÁFA-kulcs: 0, 5, 18, 27 vagy kód (AAM, TAM, EU, EUK, MAA, ÁKK, TAHK, TEHK)", example = "27")
  @NotBlank
  @Pattern(regexp = "^(0|5|18|27|AAM|TAM|EU|EUK|MAA|ÁKK|TAHK|TEHK)$", message = "érvénytelen ÁFA-kulcs")
  private String vatRate;
}
