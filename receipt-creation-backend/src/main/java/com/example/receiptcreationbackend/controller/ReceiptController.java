package com.example.receiptcreationbackend.controller;

import com.example.receiptcreationbackend.request.CreateReceiptRequest;
import com.example.receiptcreationbackend.response.PageResponse;
import com.example.receiptcreationbackend.response.ReceiptDetailResponse;
import com.example.receiptcreationbackend.response.ReceiptSummaryResponse;
import com.example.receiptcreationbackend.service.ReceiptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Nyugta végpontok.
 */
@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
@Tag(name = "Nyugták")
public class ReceiptController {

  private final ReceiptService receiptService;

  /**
   * Nyugták lapozott, rendezett listája a saját DB-ből.
   *
   * @param page oldal sorszáma (0-tól)
   * @param size oldalméret (1–100)
   * @param sort rendezési mező
   * @param direction rendezési irány
   * @return a nyugták kért oldala
   */
  @Operation(summary = "Nyugták lapozott, rendezett listája (saját DB-ből)",
      description = "Rendezési mezők: receiptNumber, issueDate, netTotal, grossTotal. Érvénytelen paraméternél 400.")
  @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PageResponse<ReceiptSummaryResponse>> getReceipts(
      @Parameter(description = "Oldal sorszáma (0-tól)") @RequestParam(defaultValue = "0") int page,
      @Parameter(description = "Oldalméret (1–100)") @RequestParam(defaultValue = "10") int size,
      @Parameter(description = "Rendezési mező") @RequestParam(defaultValue = "issueDate") String sort,
      @Parameter(description = "Rendezési irány: asc vagy desc") @RequestParam(defaultValue = "desc") String direction) {
    return ResponseEntity.ok(receiptService.getReceipts(page, size, sort, direction));
  }

  /**
   * Egy nyugta összes tárolt adata.
   *
   * @param id nyugta azonosító
   * @return a nyugta részletei
   */
  @Operation(summary = "Nyugta részletei (saját DB-ből)")
  @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ReceiptDetailResponse> getReceipt(@PathVariable Long id) {
    return ResponseEntity.ok(receiptService.getReceipt(id));
  }

  /**
   * A nyugta PDF-je (csak ha {@code SZAMLAZZ_PDF_DOWNLOAD=true} mellett jött létre).
   *
   * @param id nyugta azonosító
   * @return a PDF, vagy 404, ha nincs tárolva
   */
  @Operation(summary = "Nyugta PDF (csak ha SZAMLAZZ_PDF_DOWNLOAD=true mellett jött létre)")
  @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
  public ResponseEntity<byte[]> getReceiptPdf(@PathVariable Long id) {
    return receiptService.getReceiptPdf(id)
        .map(pdf -> ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("nyugta-" + id + ".pdf").build().toString())
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Nyugta létrehozása a Számlázz.hu-n és mentése a saját DB-be.
   *
   * @param request a nyugta adatai
   * @return 201 az új nyugtával; 200, ha ugyanazzal a callId-vel már létezett (a saját DB-ben vagy a Számlázz.hu-n)
   */
  @Operation(summary = "Nyugta létrehozása a Számlázz.hu-n és mentése a saját DB-be",
      description = "201: új nyugta jött létre; 200: ugyanazzal a callId-vel már létezett (a saját DB-ben, vagy a Számlázz.hu-n "
          + "egy korábbi kérésből; ilyenkor a válasz a korábbi nyugta, nem a mostani kérés adatai).")
  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ReceiptDetailResponse> createReceipt(@Valid @RequestBody CreateReceiptRequest request) {
    ReceiptService.CreateResult result = receiptService.createReceipt(request);
    if (!result.created()) {
      return ResponseEntity.ok(result.receipt());
    }
    return ResponseEntity.status(HttpStatus.CREATED)
        .location(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(result.receipt().getId()).toUri())
        .body(result.receipt());
  }
}
