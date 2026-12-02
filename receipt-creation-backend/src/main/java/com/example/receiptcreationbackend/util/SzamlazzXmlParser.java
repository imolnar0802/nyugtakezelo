package com.example.receiptcreationbackend.util;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.dto.VatSummaryDto;
import com.example.receiptcreationbackend.exception.SzamlazzApiException;
import com.example.receiptcreationbackend.request.SzamlazzReceiptResultDto;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Az xmlnyugtavalasz válasz XML feldolgozása.
 */
public final class SzamlazzXmlParser {

  private static final int SNIPPET_LENGTH = 300;

  private SzamlazzXmlParser() {
  }

  /**
   * Feldolgozza a Számlázz.hu válaszát.
   *
   * @param body a válasz törzse
   * @return a sikeres válasz tartalma
   * @throws SzamlazzApiException ha a válasz nem értelmezhető, vagy sikeres=false
   */
  public static SzamlazzReceiptResultDto parse(byte[] body) {
    Element root = parseDocument(body).getDocumentElement();
    if (!SzamlazzConstants.RECEIPT_RESPONSE_ROOT.equals(localName(root))) {
      throw new SzamlazzApiException("Váratlan Számlázz.hu válasz (gyökérelem: " + localName(root) + ")", null);
    }

    if (!Boolean.parseBoolean(text(root, "sikeres"))) {
      String code = text(root, "hibakod");
      String message = text(root, "hibauzenet");
      throw new SzamlazzApiException(code != null ? parseIntSafe(code) : -1, message != null ? message : "Ismeretlen Számlázz.hu hiba");
    }

    Element receipt = child(root, "nyugta");
    if (receipt == null) {
      throw new SzamlazzApiException("A Számlázz.hu válaszból hiányzik a nyugta blokk", null);
    }
    Element base = required(receipt, "alap");

    SzamlazzReceiptResultDto result = new SzamlazzReceiptResultDto();
    result.setSzamlazzId(Long.valueOf(requiredText(base, "id")));
    result.setCallId(text(base, "hivasAzonosito"));
    result.setReceiptNumber(requiredText(base, "nyugtaszam"));
    result.setType(text(base, "tipus"));
    result.setReversed(Boolean.parseBoolean(text(base, "stornozott")));
    result.setReversedReceiptNumber(text(base, "stornozottNyugtaszam"));
    result.setIssueDate(date(requiredText(base, "kelt")));
    result.setPaymentMethod(text(base, "fizmod"));
    result.setCurrency(text(base, "penznem"));
    result.setExchangeBank(text(base, "devizabank"));
    result.setExchangeRate(decimal(base, "devizaarf"));
    result.setComment(text(base, "megjegyzes"));
    result.setTestMode(Boolean.parseBoolean(text(base, "teszt")));

    for (Element tetel : children(required(receipt, "tetelek"), "tetel")) {
      result.getItems().add(new ReceiptItemDto(
          text(tetel, "megnevezes"),
          decimal(tetel, "mennyiseg"),
          text(tetel, "mennyisegiEgyseg"),
          decimal(tetel, "nettoEgysegar"),
          vatRate(tetel),
          decimal(tetel, "netto"),
          decimal(tetel, "afa"),
          decimal(tetel, "brutto")));
    }
    Element totals = required(receipt, "osszegek");
    for (Element sum : children(totals, "afakulcsossz")) {
      result.getVatSummaries().add(new VatSummaryDto(vatRate(sum), decimal(sum, "netto"), decimal(sum, "afa"), decimal(sum, "brutto")));
    }
    Element total = required(totals, "totalossz");
    result.setNetTotal(decimal(total, "netto"));
    result.setVatTotal(decimal(total, "afa"));
    result.setGrossTotal(decimal(total, "brutto"));

    String pdfBase64 = text(root, "nyugtaPdf");
    result.setPdf(pdfBase64 != null ? Base64.getMimeDecoder().decode(pdfBase64) : null);
    return result;
  }

  private static Document parseDocument(byte[] body) {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      factory.setExpandEntityReferences(false);
      DocumentBuilder builder = factory.newDocumentBuilder();
      builder.setErrorHandler(null);
      return builder.parse(new ByteArrayInputStream(body));
    } catch (Exception e) {
      String snippet = new String(body, StandardCharsets.UTF_8).strip();
      if (snippet.length() > SNIPPET_LENGTH) {
        snippet = snippet.substring(0, SNIPPET_LENGTH) + "…";
      }
      throw new SzamlazzApiException("A Számlázz.hu válasza nem értelmezhető XML: " + snippet, e);
    }
  }

  /** Az afatipus (pl. AAM), ha van, különben a numerikus afakulcs (pl. "27"). */
  private static String vatRate(Element parent) {
    String type = text(parent, "afatipus");
    if (type != null) {
      return type;
    }
    BigDecimal rate = decimal(parent, "afakulcs");
    return rate != null ? rate.stripTrailingZeros().toPlainString() : null;
  }

  private static String localName(Node node) {
    return node.getLocalName() != null ? node.getLocalName() : node.getNodeName();
  }

  private static Element child(Element parent, String name) {
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element e && name.equals(localName(e))) {
        return e;
      }
    }
    return null;
  }

  private static List<Element> children(Element parent, String name) {
    List<Element> result = new ArrayList<>();
    NodeList nodes = parent.getChildNodes();
    for (int i = 0; i < nodes.getLength(); i++) {
      if (nodes.item(i) instanceof Element e && name.equals(localName(e))) {
        result.add(e);
      }
    }
    return result;
  }

  private static Element required(Element parent, String name) {
    Element e = child(parent, name);
    if (e == null) {
      throw new SzamlazzApiException("A Számlázz.hu válaszból hiányzik: " + name, null);
    }
    return e;
  }

  private static String text(Element parent, String name) {
    Element e = child(parent, name);
    if (e == null) {
      return null;
    }
    String value = e.getTextContent().strip();
    return value.isEmpty() ? null : value;
  }

  private static String requiredText(Element parent, String name) {
    String value = text(parent, name);
    if (value == null) {
      throw new SzamlazzApiException("A Számlázz.hu válaszból hiányzik: " + name, null);
    }
    return value;
  }

  private static BigDecimal decimal(Element parent, String name) {
    String value = text(parent, name);
    if (value == null) {
      return null;
    }
    try {
      return new BigDecimal(value);
    } catch (NumberFormatException e) {
      throw new SzamlazzApiException("Hibás szám a Számlázz.hu válaszban (" + name + "): " + value, e);
    }
  }

  private static LocalDate date(String value) {
    try {
      return LocalDate.parse(value.length() > 10 ? value.substring(0, 10) : value);
    } catch (DateTimeParseException e) {
      throw new SzamlazzApiException("Hibás dátum a Számlázz.hu válaszban: " + value, e);
    }
  }

  private static int parseIntSafe(String value) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return -1;
    }
  }
}
