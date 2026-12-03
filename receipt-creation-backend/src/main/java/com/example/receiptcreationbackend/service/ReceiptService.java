package com.example.receiptcreationbackend.service;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.entity.Receipt;
import com.example.receiptcreationbackend.entity.ReceiptPdf;
import com.example.receiptcreationbackend.exception.ReceiptNotFoundException;
import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.exception.ValidationException;
import com.example.receiptcreationbackend.repository.ReceiptRepository;
import com.example.receiptcreationbackend.request.CreateReceiptItemRequest;
import com.example.receiptcreationbackend.request.CreateReceiptRequest;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import com.example.receiptcreationbackend.response.PageResponse;
import com.example.receiptcreationbackend.response.ReceiptDetailResponse;
import com.example.receiptcreationbackend.response.ReceiptSummaryResponse;
import com.example.receiptcreationbackend.util.ReceiptAmountUtil;
import com.example.receiptcreationbackend.util.SzamlazzConstants;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nyugták üzleti logikája: listázás, részletek, létrehozás a Számlázz.hu-n és mentés a saját DB-be.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

  /** A lista rendezhető mezői. */
  public static final List<String> SORT_FIELDS = List.of("receiptNumber", "issueDate", "netTotal", "grossTotal");

  /** A legnagyobb kérhető oldalméret. */
  public static final int MAX_PAGE_SIZE = 100;

  private final ReceiptRepository receiptRepository;

  private final SzamlazzExternalApiService szamlazzExternalApiService;

  private final ModelMapper modelMapper;

  /**
   * Nyugták egy oldala a saját DB-ből, a megadott mező szerint rendezve. Azonos értékeknél az azonosító dönt, így a
   * sorrend lapozáskor is stabil.
   *
   * @param page oldal sorszáma (0-tól)
   * @param size oldalméret (1–{@value #MAX_PAGE_SIZE})
   * @param sort rendezési mező ({@link #SORT_FIELDS})
   * @param direction rendezési irány (asc vagy desc)
   * @return a nyugták kért oldala
   * @throws ValidationException ha valamelyik paraméter érvénytelen
   */
  @Transactional(readOnly = true)
  public PageResponse<ReceiptSummaryResponse> getReceipts(int page, int size, String sort, String direction) {
    if (page < 0) {
      throw new ValidationException("Az oldal sorszáma nem lehet negatív");
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new ValidationException("Az oldalméret 1 és " + MAX_PAGE_SIZE + " között lehet");
    }
    if (!SORT_FIELDS.contains(sort)) {
      throw new ValidationException("Ismeretlen rendezési mező: " + sort + " (megengedett: " + String.join(", ", SORT_FIELDS) + ")");
    }
    Sort.Direction dir = Sort.Direction.fromOptionalString(direction)
        .orElseThrow(() -> new ValidationException("A rendezési irány asc vagy desc lehet"));
    PageRequest pageRequest = PageRequest.of(page, size, Sort.by(dir, sort, "id"));
    return PageResponse.of(receiptRepository.findAll(pageRequest),
        receipt -> modelMapper.map(receipt, ReceiptSummaryResponse.class));
  }

  /**
   * Egy nyugta összes tárolt adata.
   *
   * @param id nyugta azonosító
   * @return a nyugta részletei
   * @throws ReceiptNotFoundException ha nincs ilyen nyugta
   */
  @Transactional(readOnly = true)
  public ReceiptDetailResponse getReceipt(Long id) {
    return receiptRepository.findWithItemsById(id)
        .map(receipt -> modelMapper.map(receipt, ReceiptDetailResponse.class))
        .orElseThrow(() -> new ReceiptNotFoundException(id));
  }

  /**
   * A nyugta PDF-je, ha a létrehozáskor kértük.
   *
   * @param id nyugta azonosító
   * @return a PDF, vagy üres, ha nincs tárolva
   * @throws ReceiptNotFoundException ha nincs ilyen nyugta
   */
  @Transactional(readOnly = true)
  public Optional<byte[]> getReceiptPdf(Long id) {
    Receipt receipt = receiptRepository.findById(id).orElseThrow(() -> new ReceiptNotFoundException(id));
    return Optional.ofNullable(receipt.getPdfDocument()).map(ReceiptPdf::getContent);
  }

  /**
   * Nyugta létrehozása a Számlázz.hu-n, majd a válasz mentése a saját DB-be.
   *
   * <p>Szándékosan nem fut tranzakcióban: a külső hívás idejére nem tartunk nyitva DB tranzakciót. Idempotens: ugyanazzal
   * a callId-vel érkező ismételt kérés a már mentett nyugtát adja vissza, nem hoz létre újat. Ha a Számlázz.hu szerint a
   * hívásazonosító már létezik (egy korábbi kérés ott létrehozta a nyugtát, de nálunk nem mentődött el, pl. időtúllépés
   * miatt), a nyugtát hívásazonosító alapján lekérdezi és azt menti.
   *
   * @param request a létrehozandó nyugta adatai
   * @return a mentett nyugta és hogy új nyugta jött-e létre
   */
  public CreateResult createReceipt(CreateReceiptRequest request) {
    boolean hasCallId = request.getCallId() != null && !request.getCallId().isBlank();
    if (hasCallId) {
      Optional<Receipt> existing = receiptRepository.findByCallId(request.getCallId());
      if (existing.isPresent()) {
        return new CreateResult(getReceipt(existing.get().getId()), false);
      }
    }
    validateCurrency(request);

    String callId = hasCallId ? request.getCallId() : UUID.randomUUID().toString();
    SzamlazzReceiptRequestDto szamlazzRequest = toSzamlazzRequest(request, callId);
    SzamlazzReceiptResultDto result;
    boolean recovered = false;
    try {
      result = szamlazzExternalApiService.createReceipt(szamlazzRequest);
    } catch (SzamlazzApiException e) {
      result = recover(szamlazzRequest, e);
      recovered = true;
    }

    Receipt receipt = modelMapper.map(result, Receipt.class);
    receipt.setPrefix(prefixOf(result.getReceiptNumber(), request.getPrefix()));
    receipt.setCallId(result.getCallId() != null ? result.getCallId() : callId);
    receipt.setPdfDocument(result.getPdf() != null ? new ReceiptPdf(result.getPdf()) : null);
    receipt.setHasPdf(result.getPdf() != null);
    receipt.setCreatedAt(Instant.now());
    Receipt saved;
    try {
      saved = receiptRepository.save(receipt);
    } catch (DataIntegrityViolationException e) {
      Receipt concurrent = receiptRepository.findByCallId(receipt.getCallId()).orElseThrow(() -> e);
      return new CreateResult(getReceipt(concurrent.getId()), false);
    }
    return new CreateResult(modelMapper.map(saved, ReceiptDetailResponse.class), !recovered);
  }

  /**
   * 338-as hibánál (a hívásazonosító már létezik a Számlázz.hu-n) lekérdezi a korábbi kéréssel létrejött nyugtát.
   * Minden más hibát továbbdob.
   */
  private SzamlazzReceiptResultDto recover(SzamlazzReceiptRequestDto request, SzamlazzApiException e) {
    if (!e.isBusinessError() || e.getErrorCode() != SzamlazzConstants.ERROR_DUPLICATE_CALL_ID) {
      throw e;
    }
    log.warn("A hívásazonosító már létezik a Számlázz.hu-n ({}), a nyugtát lekérdezzük", request.getCallId());
    SzamlazzReceiptResultDto recovered;
    try {
      recovered = szamlazzExternalApiService.getReceiptByCallId(request.getCallId());
    } catch (SzamlazzApiException getError) {
      log.warn("A nyugta lekérdezése hívásazonosító alapján sikertelen: {}", getError.getMessage());
      e.addSuppressed(getError);
      throw e;
    }
    if (recovered.getCallId() != null && !recovered.getCallId().equals(request.getCallId())) {
      throw e;
    }
    return recovered;
  }

  /** A nyugtaszám előtagja (ELOTAG-ÉÉÉÉ-SORSZÁM formátum), ha nem bontható, a kért előtag. */
  private static String prefixOf(String receiptNumber, String fallback) {
    int dash = receiptNumber != null ? receiptNumber.indexOf('-') : -1;
    return dash > 0 ? receiptNumber.substring(0, dash) : fallback;
  }

  private void validateCurrency(CreateReceiptRequest request) {
    boolean missingExchangeData = request.getExchangeBank() == null || request.getExchangeBank().isBlank() || request.getExchangeRate() == null;
    if (!ReceiptAmountUtil.isForint(request.getCurrency()) && missingExchangeData) {
      throw new ValidationException("Nem forintos nyugtánál a devizabank és a devizaárfolyam megadása kötelező");
    }
  }

  private SzamlazzReceiptRequestDto toSzamlazzRequest(CreateReceiptRequest request, String callId) {
    boolean forint = ReceiptAmountUtil.isForint(request.getCurrency());
    List<ReceiptItemDto> items = request.getItems().stream()
        .map(item -> toItemDto(item, request.getCurrency()))
        .toList();
    return new SzamlazzReceiptRequestDto(
        callId,
        request.getPrefix(),
        request.getPaymentMethod(),
        request.getCurrency(),
        forint ? null : request.getExchangeBank(),
        forint ? null : request.getExchangeRate(),
        request.getComment(),
        items);
  }

  private static ReceiptItemDto toItemDto(CreateReceiptItemRequest item, String currency) {
    ReceiptAmountUtil.Amounts amounts = ReceiptAmountUtil.calculate(item.getQuantity(), item.getNetUnitPrice(), item.getVatRate(), currency);
    return new ReceiptItemDto(item.getName(), item.getQuantity(), item.getUnit(), item.getNetUnitPrice(), item.getVatRate(),
        amounts.net(), amounts.vat(), amounts.gross());
  }

  /**
   * Nyugta létrehozás eredménye.
   *
   * @param receipt a mentett nyugta
   * @param created true, ha ez a kérés hozta létre a nyugtát; false, ha már létezett (idempotens ismétlés, vagy egy
   *     korábbi kérés a Számlázz.hu-n létrehozta és most onnan lett lekérdezve)
   */
  public record CreateResult(ReceiptDetailResponse receipt, boolean created) {
  }
}
