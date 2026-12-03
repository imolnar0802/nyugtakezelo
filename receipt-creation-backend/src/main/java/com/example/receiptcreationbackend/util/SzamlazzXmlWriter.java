package com.example.receiptcreationbackend.util;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import java.io.StringWriter;
import java.math.BigDecimal;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

/**
 * Az xmlnyugtacreate kérés XML-jét állítja elő.
 *
 * <p>StAX-szal írjuk, így a mezők sorrendje pontosan a dokumentáció szerinti (a Számlázz.hu szerint a sorrend kötött),
 * és csak a kötelező, illetve a megadott opcionális mezők kerülnek bele.
 */
public final class SzamlazzXmlWriter {

  private static final String XSI = "http://www.w3.org/2001/XMLSchema-instance";

  private SzamlazzXmlWriter() {
  }

  /**
   * Előállítja a nyugta létrehozás XML-t.
   *
   * @param request a nyugta adatai
   * @param agentKey Számlázz.hu Agent kulcs
   * @param pdfDownload kérjen-e PDF-et a válaszba
   * @return az XML szövegként
   */
  public static String write(SzamlazzReceiptRequestDto request, String agentKey, boolean pdfDownload) {
    StringWriter out = new StringWriter();
    try {
      XMLStreamWriter w = XMLOutputFactory.newInstance().createXMLStreamWriter(out);
      startDocument(w, "xmlnyugtacreate", SzamlazzConstants.RECEIPT_CREATE_NAMESPACE, SzamlazzConstants.RECEIPT_CREATE_SCHEMA_LOCATION);
      settings(w, agentKey, pdfDownload);

      w.writeStartElement("fejlec");
      optional(w, "hivasAzonosito", request.getCallId());
      element(w, "elotag", request.getPrefix());
      element(w, "fizmod", request.getPaymentMethod());
      element(w, "penznem", request.getCurrency());
      if (request.getExchangeRate() != null) {
        element(w, "devizaarf", request.getExchangeRate().toPlainString());
      }
      optional(w, "devizabank", request.getExchangeBank());
      optional(w, "megjegyzes", request.getComment());
      w.writeEndElement();

      w.writeStartElement("tetelek");
      for (ReceiptItemDto item : request.getItems()) {
        w.writeStartElement("tetel");
        element(w, "megnevezes", item.getName());
        element(w, "mennyiseg", number(item.getQuantity()));
        element(w, "mennyisegiEgyseg", item.getUnit());
        element(w, "nettoEgysegar", number(item.getNetUnitPrice()));
        element(w, "afakulcs", item.getVatRate());
        element(w, "netto", number(item.getNetAmount()));
        element(w, "afa", number(item.getVatAmount()));
        element(w, "brutto", number(item.getGrossAmount()));
        w.writeEndElement();
      }
      w.writeEndElement();

      w.writeEndElement();
      w.writeEndDocument();
      w.close();
    } catch (XMLStreamException e) {
      throw new IllegalStateException("Nyugta XML összeállítása sikertelen", e);
    }
    return out.toString();
  }

  /**
   * Előállítja a nyugta lekérdezés (xmlnyugtaget) XML-t hívásazonosító alapján.
   *
   * @param callId a létrehozáskor küldött hívásazonosító
   * @param agentKey Számlázz.hu Agent kulcs
   * @param pdfDownload kérjen-e PDF-et a válaszba
   * @return az XML szövegként
   */
  public static String writeGetByCallId(String callId, String agentKey, boolean pdfDownload) {
    StringWriter out = new StringWriter();
    try {
      XMLStreamWriter w = XMLOutputFactory.newInstance().createXMLStreamWriter(out);
      startDocument(w, "xmlnyugtaget", SzamlazzConstants.RECEIPT_GET_NAMESPACE, SzamlazzConstants.RECEIPT_GET_SCHEMA_LOCATION);
      settings(w, agentKey, pdfDownload);
      w.writeStartElement("fejlec");
      element(w, "hivasAzonosito", callId);
      w.writeEndElement();
      w.writeEndElement();
      w.writeEndDocument();
      w.close();
    } catch (XMLStreamException e) {
      throw new IllegalStateException("Nyugta lekérdezés XML összeállítása sikertelen", e);
    }
    return out.toString();
  }

  private static void startDocument(XMLStreamWriter w, String root, String namespace, String schemaLocation) throws XMLStreamException {
    w.writeStartDocument("UTF-8", "1.0");
    w.writeStartElement(root);
    w.writeDefaultNamespace(namespace);
    w.writeNamespace("xsi", XSI);
    w.writeAttribute(XSI, "schemaLocation", schemaLocation);
  }

  private static void settings(XMLStreamWriter w, String agentKey, boolean pdfDownload) throws XMLStreamException {
    w.writeStartElement("beallitasok");
    element(w, "szamlaagentkulcs", agentKey);
    element(w, "pdfLetoltes", String.valueOf(pdfDownload));
    w.writeEndElement();
  }

  private static String number(BigDecimal value) {
    return value.stripTrailingZeros().toPlainString();
  }

  private static void optional(XMLStreamWriter w, String name, String value) throws XMLStreamException {
    if (value != null && !value.isBlank()) {
      element(w, name, value);
    }
  }

  private static void element(XMLStreamWriter w, String name, String value) throws XMLStreamException {
    w.writeStartElement(name);
    w.writeCharacters(value);
    w.writeEndElement();
  }
}
