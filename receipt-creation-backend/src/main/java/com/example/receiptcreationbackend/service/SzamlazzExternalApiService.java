package com.example.receiptcreationbackend.service;

import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import com.example.receiptcreationbackend.util.SzamlazzConstants;
import com.example.receiptcreationbackend.util.SzamlazzXmlParser;
import com.example.receiptcreationbackend.util.SzamlazzXmlWriter;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Számlázz.hu Agent hívások (nyugta létrehozás).
 *
 * <p>Az xmlnyugtacreate XML-t multipart/form-data kérésben, fájlként küldjük az
 * {@value SzamlazzConstants#RECEIPT_CREATE_FILE_FIELD} mezőben; a válasz egy xmlnyugtavalasz XML.
 */
@Slf4j
@Service
public class SzamlazzExternalApiService {

  private final RestClient restClient;

  private final String agentKey;

  private final boolean pdfDownload;

  /**
   * Létrehozza a szolgáltatást.
   *
   * @param restClient a Számlázz.hu RestClient (saját truststore-ral)
   * @param agentKey Számlázz.hu Agent kulcs
   * @param pdfDownload kérjen-e PDF-et a válaszba
   */
  public SzamlazzExternalApiService(
      @Qualifier("szamlazzRestClient") RestClient restClient,
      @Value("${external.api.szamlazz.agent-key:}") String agentKey,
      @Value("${external.api.szamlazz.pdf-download:false}") boolean pdfDownload) {
    this.restClient = restClient;
    this.agentKey = agentKey;
    this.pdfDownload = pdfDownload;
  }

  /**
   * Nyugtát hoz létre a Számlázz.hu-n.
   *
   * @param request a nyugta adatai számított összegekkel
   * @return a Számlázz.hu válaszának feldolgozott tartalma
   * @throws SzamlazzApiException hiba esetén
   */
  public SzamlazzReceiptResultDto createReceipt(SzamlazzReceiptRequestDto request) {
    requireAgentKey();
    log.info("Számlázz.hu nyugta létrehozás indul (hivasAzonosito={}, elotag={})", request.getCallId(), request.getPrefix());
    String xml = SzamlazzXmlWriter.write(request, agentKey, pdfDownload);
    SzamlazzReceiptResultDto result = SzamlazzXmlParser.parse(send(SzamlazzConstants.RECEIPT_CREATE_FILE_FIELD, xml));
    log.info("Számlázz.hu nyugta létrejött: {} (hivasAzonosito={}, teszt={})", result.getReceiptNumber(), request.getCallId(), result.isTestMode());
    return result;
  }

  /**
   * Egy már létrehozott nyugta lekérdezése a létrehozáskor küldött hívásazonosító alapján (xmlnyugtaget).
   *
   * <p>Akkor kell, ha a Számlázz.hu a létrehozásra 338-as hibát ad (a hívásazonosító már létezik), mert a nyugta egy
   * korábbi, nálunk nem mentett kérésből már létrejött.
   *
   * @param callId hívásazonosító
   * @return a nyugta adatai
   * @throws SzamlazzApiException hiba esetén
   */
  public SzamlazzReceiptResultDto getReceiptByCallId(String callId) {
    requireAgentKey();
    log.info("Számlázz.hu nyugta lekérdezés hívásazonosító alapján (hivasAzonosito={})", callId);
    String xml = SzamlazzXmlWriter.writeGetByCallId(callId, agentKey, pdfDownload);
    return SzamlazzXmlParser.parse(send(SzamlazzConstants.RECEIPT_GET_FILE_FIELD, xml));
  }

  private void requireAgentKey() {
    if (agentKey == null || agentKey.isBlank()) {
      throw new SzamlazzApiException("Nincs beállítva Számlázz.hu Agent kulcs (SZAMLAZZ_AGENT_KEY)", null);
    }
  }

  private byte[] send(String fileField, String xml) {
    MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
    form.add(fileField, new ByteArrayResource(xml.getBytes(StandardCharsets.UTF_8)) {
      @Override
      public String getFilename() {
        return "nyugta.xml";
      }
    });

    byte[] body;
    try {
      body = restClient.post()
          .contentType(MediaType.MULTIPART_FORM_DATA)
          .body(form)
          .retrieve()
          .body(byte[].class);
    } catch (RestClientException e) {
      throw new SzamlazzApiException("Számlázz.hu hívás sikertelen: " + e.getMessage(), e);
    }
    if (body == null || body.length == 0) {
      throw new SzamlazzApiException("Üres válasz a Számlázz.hu-tól", null);
    }
    return body;
  }
}
