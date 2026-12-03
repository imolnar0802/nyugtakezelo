package com.example.receiptcreationbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import com.example.receiptcreationbackend.util.SzamlazzTestData;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SzamlazzExternalApiServiceTest {

  private static final String URL = "https://www.szamlazz.hu/szamla/";

  private final SzamlazzReceiptRequestDto request = new SzamlazzReceiptRequestDto("call-1", "NYGTA", "készpénz", "HUF", null, null, null,
      List.of(new ReceiptItemDto("Kávé", BigDecimal.TWO, "db", new BigDecimal("450"), "27", new BigDecimal("900"), new BigDecimal("243"),
          new BigDecimal("1143"))));

  private MockRestServiceServer server;

  private SzamlazzExternalApiService service;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder().baseUrl(URL);
    server = MockRestServiceServer.bindTo(builder).build();
    service = new SzamlazzExternalApiService(builder.build(), "SECRET-KEY", false);
  }

  @Test
  void sendsXmlAsMultipartFileAndParsesResponse() {
    server.expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
        .andExpect(req -> {
          String body = req.getBody().toString();
          assertThat(body).contains("name=\"action-szamla_agent_nyugta_create\"");
          assertThat(body).contains("filename=\"nyugta.xml\"");
          assertThat(body).contains("<szamlaagentkulcs>SECRET-KEY</szamlaagentkulcs>");
          assertThat(body).contains("<pdfLetoltes>false</pdfLetoltes>");
        })
        .andRespond(withSuccess(SzamlazzTestData.successBytes(), MediaType.APPLICATION_XML));

    SzamlazzReceiptResultDto result = service.createReceipt(request);

    assertThat(result.getReceiptNumber()).isEqualTo("NYGTA-2026-7");
    server.verify();
  }

  @Test
  void queriesReceiptByCallId() {
    server.expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(req -> {
          String body = req.getBody().toString();
          assertThat(body).contains("name=\"action-szamla_agent_nyugta_get\"");
          assertThat(body).contains("<xmlnyugtaget");
          assertThat(body).contains("<szamlaagentkulcs>SECRET-KEY</szamlaagentkulcs>");
          assertThat(body).contains("<fejlec><hivasAzonosito>call-1</hivasAzonosito></fejlec>");
        })
        .andRespond(withSuccess(SzamlazzTestData.successBytes(), MediaType.APPLICATION_XML));

    SzamlazzReceiptResultDto result = service.getReceiptByCallId("call-1");

    assertThat(result.getReceiptNumber()).isEqualTo("NYGTA-2026-7");
    server.verify();
  }

  @Test
  void wrapsHttpErrorAsTechnicalError() {
    server.expect(requestTo(URL)).andRespond(withServerError());

    assertThatThrownBy(() -> service.createReceipt(request))
        .isInstanceOfSatisfying(SzamlazzApiException.class, e -> assertThat(e.isBusinessError()).isFalse());
  }

  @Test
  void failsFastWithoutAgentKey() {
    SzamlazzExternalApiService noKey = new SzamlazzExternalApiService(RestClient.create(), "", false);

    assertThatThrownBy(() -> noKey.createReceipt(request))
        .isInstanceOf(SzamlazzApiException.class)
        .hasMessageContaining("SZAMLAZZ_AGENT_KEY");
  }
}
