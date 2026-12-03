package com.example.receiptcreationbackend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import com.example.receiptcreationbackend.service.SzamlazzExternalApiService;
import com.example.receiptcreationbackend.util.SzamlazzTestData;
import com.example.receiptcreationbackend.util.SzamlazzXmlParser;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReceiptControllerTest {

  private static final String VALID_REQUEST = """
      {
        "callId": "call-1",
        "prefix": "NYGTA",
        "paymentMethod": "készpénz",
        "currency": "HUF",
        "comment": "Köszönjük",
        "items": [
          {"name": "Kávé", "quantity": 2, "unit": "db", "netUnitPrice": 450, "vatRate": "27"},
          {"name": "Szatyor", "quantity": 1, "unit": "db", "netUnitPrice": 50, "vatRate": "AAM"}
        ]
      }
      """;

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private SzamlazzExternalApiService szamlazzExternalApiService;

  @Test
  void listsSeededReceipts() throws Exception {
    mvc.perform(get("/api/receipts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(3)))
        .andExpect(jsonPath("$.content[0].receiptNumber").value("TESZT-MINTA-3"))
        .andExpect(jsonPath("$.content[0].netTotal").value(2165))
        .andExpect(jsonPath("$.content[0].grossTotal").value(2509))
        .andExpect(jsonPath("$.page").value(0))
        .andExpect(jsonPath("$.size").value(10))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(1));
  }

  @Test
  void pagesReceipts() throws Exception {
    mvc.perform(get("/api/receipts").param("page", "1").param("size", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].receiptNumber").value("TESZT-MINTA-1"))
        .andExpect(jsonPath("$.page").value(1))
        .andExpect(jsonPath("$.size").value(2))
        .andExpect(jsonPath("$.totalElements").value(3))
        .andExpect(jsonPath("$.totalPages").value(2));
  }

  @Test
  void sortsReceiptsByRequestedField() throws Exception {
    mvc.perform(get("/api/receipts").param("sort", "receiptNumber").param("direction", "asc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].receiptNumber").value("TESZT-MINTA-1"))
        .andExpect(jsonPath("$.content[1].receiptNumber").value("TESZT-MINTA-2"))
        .andExpect(jsonPath("$.content[2].receiptNumber").value("TESZT-MINTA-3"));
  }

  @Test
  void rejectsInvalidListParameters() throws Exception {
    mvc.perform(get("/api/receipts").param("sort", "comment")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/receipts").param("direction", "up")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/receipts").param("size", "0")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/receipts").param("size", "101")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/receipts").param("page", "-1")).andExpect(status().isBadRequest());
  }

  @Test
  void returnsDetailsWithItems() throws Exception {
    mvc.perform(get("/api/receipts/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.receiptNumber").value("TESZT-MINTA-1"))
        .andExpect(jsonPath("$.items", hasSize(2)))
        .andExpect(jsonPath("$.items[0].name").value("Kávé"))
        .andExpect(jsonPath("$.vatSummaries", hasSize(2)));
  }

  @Test
  void returns404ForUnknownReceipt() throws Exception {
    mvc.perform(get("/api/receipts/999"))
        .andExpect(status().isNotFound());
  }

  @Test
  void createsReceiptAndIsIdempotentOnCallId() throws Exception {
    when(szamlazzExternalApiService.createReceipt(any())).thenReturn(SzamlazzXmlParser.parse(SzamlazzTestData.successBytes()));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.receiptNumber").value("NYGTA-2026-7"))
        .andExpect(jsonPath("$.szamlazzId").value(12345))
        .andExpect(jsonPath("$.items", hasSize(2)))
        .andExpect(jsonPath("$.vatSummaries", hasSize(2)))
        .andExpect(jsonPath("$.prefix").value("NYGTA"));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.receiptNumber").value("NYGTA-2026-7"));

    mvc.perform(get("/api/receipts")).andExpect(jsonPath("$.totalElements").value(4));

    ArgumentCaptor<SzamlazzReceiptRequestDto> captor = ArgumentCaptor.forClass(SzamlazzReceiptRequestDto.class);
    verify(szamlazzExternalApiService, times(1)).createReceipt(captor.capture());
    assertThat(captor.getValue().getCallId()).isEqualTo("call-1");
    assertThat(captor.getValue().getItems().get(0).getGrossAmount()).isEqualByComparingTo("1143");
  }

  @Test
  void recoversReceiptWhenCallIdAlreadyExistsAtSzamlazz() throws Exception {
    when(szamlazzExternalApiService.createReceipt(any())).thenThrow(new SzamlazzApiException(338, "A hívásazonosító már létezik"));
    when(szamlazzExternalApiService.getReceiptByCallId("call-1")).thenReturn(SzamlazzXmlParser.parse(SzamlazzTestData.successBytes()));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST.replace("\"NYGTA\"", "\"MAS\"")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.receiptNumber").value("NYGTA-2026-7"))
        .andExpect(jsonPath("$.prefix").value("NYGTA"))
        .andExpect(jsonPath("$.callId").value("call-1"));

    mvc.perform(get("/api/receipts")).andExpect(jsonPath("$.totalElements").value(4));
  }

  @Test
  void returns409WhenCallIdExistsButReceiptCannotBeQueried() throws Exception {
    when(szamlazzExternalApiService.createReceipt(any())).thenThrow(new SzamlazzApiException(338, "A hívásazonosító már létezik"));
    when(szamlazzExternalApiService.getReceiptByCallId(any())).thenThrow(new SzamlazzApiException(339, "Nem létező nyugta"));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.szamlazzErrorCode").value(338));
  }

  @Test
  void servesStoredPdf() throws Exception {
    SzamlazzReceiptResultDto result = SzamlazzXmlParser.parse(SzamlazzTestData.successBytes());
    result.setPdf(new byte[] {'%', 'P', 'D', 'F'});
    when(szamlazzExternalApiService.createReceipt(any())).thenReturn(result);

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.hasPdf").value(true));

    mvc.perform(get("/api/receipts/4/pdf"))
        .andExpect(status().isOk())
        .andExpect(content().bytes(new byte[] {'%', 'P', 'D', 'F'}));
    mvc.perform(get("/api/receipts/1/pdf")).andExpect(status().isNotFound());
  }

  @Test
  void rejectsInvalidRequest() throws Exception {
    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"prefix": "kisbetu", "paymentMethod": "", "currency": "HUF", "items": []}
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.prefix").exists())
        .andExpect(jsonPath("$.errors.paymentMethod").exists())
        .andExpect(jsonPath("$.errors.items").exists());
  }

  @Test
  void requiresExchangeDataForForeignCurrency() throws Exception {
    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST.replace("\"HUF\"", "\"EUR\"")))
        .andExpect(status().isBadRequest());
  }

  @Test
  void mapsSzamlazzBusinessErrorTo422() throws Exception {
    when(szamlazzExternalApiService.createReceipt(any())).thenThrow(new SzamlazzApiException(202, "Érvénytelen előtag"));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.szamlazzErrorCode").value(202))
        .andExpect(jsonPath("$.detail").value("Érvénytelen előtag"));
  }

  @Test
  void mapsSzamlazzTechnicalErrorTo502() throws Exception {
    when(szamlazzExternalApiService.createReceipt(any())).thenThrow(new SzamlazzApiException("Timeout", null));

    mvc.perform(post("/api/receipts").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
        .andExpect(status().isBadGateway());
  }
}
