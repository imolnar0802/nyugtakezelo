package com.example.receiptcreationbackend.config;

import com.example.receiptcreationbackend.entity.Receipt;
import com.example.receiptcreationbackend.entity.ReceiptItem;
import com.example.receiptcreationbackend.entity.VatSummary;
import com.example.receiptcreationbackend.repository.ReceiptRepository;
import com.example.receiptcreationbackend.util.ReceiptAmountUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Induláskor a {@code seed/receipts.json} teszt nyugtáit tölti az üres DB-be (Számlázz.hu hívás nélkül).
 * Kikapcsolható: {@code SEED_DATA_ENABLED=false}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed-data.enabled", havingValue = "true", matchIfMissing = true)
public class SeedDataRunner implements ApplicationRunner {

  private static final String CURRENCY = "HUF";

  private static final ClassPathResource SEED_FILE = new ClassPathResource("seed/receipts.json");

  private final ReceiptRepository receiptRepository;

  private final ObjectMapper objectMapper;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (receiptRepository.count() > 0) {
      return;
    }
    List<SeedReceipt> seed = readSeed();
    receiptRepository.saveAll(seed.stream().map(this::receipt).toList());
    log.info("Teszt nyugták betöltve: {} db", receiptRepository.count());
  }

  private List<SeedReceipt> readSeed() {
    try (InputStream in = SEED_FILE.getInputStream()) {
      return objectMapper.readValue(in, new TypeReference<List<SeedReceipt>>() {});
    } catch (IOException e) {
      throw new UncheckedIOException("Nem olvasható a teszt adat fájl: " + SEED_FILE.getPath(), e);
    }
  }

  private Receipt receipt(SeedReceipt data) {
    Receipt receipt = new Receipt();
    receipt.setReceiptNumber(data.receiptNumber());
    receipt.setType("NY");
    receipt.setIssueDate(data.issueDate());
    receipt.setPrefix("TESZT");
    receipt.setPaymentMethod(data.paymentMethod());
    receipt.setCurrency(CURRENCY);
    receipt.setComment(data.comment());
    receipt.setTestMode(true);
    receipt.setCreatedAt(Instant.now());

    BigDecimal net = BigDecimal.ZERO;
    BigDecimal vat = BigDecimal.ZERO;
    Map<String, VatSummary> byRate = new LinkedHashMap<>();
    for (SeedItem item : data.items()) {
      ReceiptAmountUtil.Amounts amounts = ReceiptAmountUtil.calculate(item.quantity(), item.netUnitPrice(), item.vatRate(), CURRENCY);
      ReceiptItem entity = new ReceiptItem();
      entity.setName(item.name());
      entity.setQuantity(item.quantity());
      entity.setUnit(item.unit());
      entity.setNetUnitPrice(item.netUnitPrice());
      entity.setVatRate(item.vatRate());
      entity.setNetAmount(amounts.net());
      entity.setVatAmount(amounts.vat());
      entity.setGrossAmount(amounts.gross());
      receipt.getItems().add(entity);

      net = net.add(amounts.net());
      vat = vat.add(amounts.vat());
      byRate.merge(item.vatRate(), new VatSummary(item.vatRate(), amounts.net(), amounts.vat(), amounts.gross()),
          (x, y) -> new VatSummary(x.getVatRate(),
              x.getNetAmount().add(y.getNetAmount()),
              x.getVatAmount().add(y.getVatAmount()),
              x.getGrossAmount().add(y.getGrossAmount())));
    }
    receipt.getVatSummaries().addAll(byRate.values());
    receipt.setNetTotal(net);
    receipt.setVatTotal(vat);
    receipt.setGrossTotal(net.add(vat));
    return receipt;
  }

  /** Teszt nyugta a seed fájlból. */
  record SeedReceipt(String receiptNumber, LocalDate issueDate, String paymentMethod, String comment, List<SeedItem> items) {
  }

  /** Teszt nyugta tétel a seed fájlból. */
  record SeedItem(String name, BigDecimal quantity, String unit, BigDecimal netUnitPrice, String vatRate) {
  }
}
