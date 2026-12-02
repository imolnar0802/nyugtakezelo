package com.example.receiptcreationbackend.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.dto.VatSummaryDto;
import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SzamlazzXmlParserTest {

  @Test
  void parsesSuccessfulResponse() {
    SzamlazzReceiptResultDto r = SzamlazzXmlParser.parse(SzamlazzTestData.successBytes());

    assertThat(r.getSzamlazzId()).isEqualTo(12345L);
    assertThat(r.getReceiptNumber()).isEqualTo("NYGTA-2026-7");
    assertThat(r.getCallId()).isEqualTo("call-1");
    assertThat(r.getIssueDate()).isEqualTo(LocalDate.of(2026, 12, 2));
    assertThat(r.isTestMode()).isTrue();
    assertThat(r.getItems()).extracting(ReceiptItemDto::getVatRate).containsExactly("27", "AAM");
    assertThat(r.getVatSummaries()).extracting(VatSummaryDto::getVatRate).containsExactly("27", "AAM");
    assertThat(r.getNetTotal()).isEqualByComparingTo(new BigDecimal("950"));
    assertThat(r.getGrossTotal()).isEqualByComparingTo(new BigDecimal("1193"));
    assertThat(r.getPdf()).isNull();
  }

  @Test
  void throwsBusinessErrorWhenNotSuccessful() {
    String xml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <xmlnyugtavalasz xmlns="http://www.szamlazz.hu/xmlnyugtavalasz">
          <sikeres>false</sikeres>
          <hibakod>337</hibakod>
          <hibauzenet>Az előtag csak nagybetűt és számot tartalmazhat</hibauzenet>
        </xmlnyugtavalasz>
        """.strip();

    assertThatThrownBy(() -> SzamlazzXmlParser.parse(xml.getBytes(StandardCharsets.UTF_8)))
        .isInstanceOfSatisfying(SzamlazzApiException.class, e -> {
          assertThat(e.isBusinessError()).isTrue();
          assertThat(e.getErrorCode()).isEqualTo(337);
          assertThat(e.getMessage()).contains("előtag");
        });
  }

  @Test
  void throwsTechnicalErrorOnNonXml() {
    assertThatThrownBy(() -> SzamlazzXmlParser.parse("[ERR] Hiba".getBytes(StandardCharsets.UTF_8)))
        .isInstanceOfSatisfying(SzamlazzApiException.class, e -> assertThat(e.isBusinessError()).isFalse());
  }
}
