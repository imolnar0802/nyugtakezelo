package com.example.receiptcreationbackend.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.receiptcreationbackend.dto.ReceiptItemDto;
import com.example.receiptcreationbackend.request.SzamlazzReceiptRequestDto;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

class SzamlazzXmlWriterTest {

  private static final List<ReceiptItemDto> ITEMS = List.of(new ReceiptItemDto("Kávé", new BigDecimal("2"), "db",
      new BigDecimal("450.00"), "27", new BigDecimal("900"), new BigDecimal("243"), new BigDecimal("1143")));

  @Test
  void writesElementsInDocumentedOrder() throws Exception {
    SzamlazzReceiptRequestDto request = new SzamlazzReceiptRequestDto("call-1", "NYGTA", "készpénz", "HUF", null, null,
        "Köszönjük & viszlát", ITEMS);

    Element root = parse(SzamlazzXmlWriter.write(request, "KEY", false));

    assertThat(root.getLocalName()).isEqualTo("xmlnyugtacreate");
    assertThat(root.getNamespaceURI()).isEqualTo("http://www.szamlazz.hu/xmlnyugtacreate");
    assertThat(childNames(root)).containsExactly("beallitasok", "fejlec", "tetelek");
    assertThat(childNames(child(root, "beallitasok"))).containsExactly("szamlaagentkulcs", "pdfLetoltes");
    assertThat(childNames(child(root, "fejlec"))).containsExactly("hivasAzonosito", "elotag", "fizmod", "penznem", "megjegyzes");
    Element tetel = child(child(root, "tetelek"), "tetel");
    assertThat(childNames(tetel)).containsExactly("megnevezes", "mennyiseg", "mennyisegiEgyseg", "nettoEgysegar", "afakulcs",
        "netto", "afa", "brutto");

    assertThat(child(child(root, "beallitasok"), "pdfLetoltes").getTextContent()).isEqualTo("false");
    assertThat(child(tetel, "nettoEgysegar").getTextContent()).isEqualTo("450");
    assertThat(child(child(root, "fejlec"), "megjegyzes").getTextContent()).isEqualTo("Köszönjük & viszlát");
  }

  @Test
  void writesForeignCurrencyFieldsInOrder() throws Exception {
    SzamlazzReceiptRequestDto eur = new SzamlazzReceiptRequestDto(null, "NYGTA", "bankkártya", "EUR", "MNB",
        new BigDecimal("395.12"), null, ITEMS);

    Element root = parse(SzamlazzXmlWriter.write(eur, "KEY", true));

    assertThat(childNames(child(root, "fejlec"))).containsExactly("elotag", "fizmod", "penznem", "devizaarf", "devizabank");
    assertThat(child(child(root, "beallitasok"), "pdfLetoltes").getTextContent()).isEqualTo("true");
  }

  private static Element parse(String xml) throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
  }

  private static Element child(Element parent, String name) {
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element e && name.equals(e.getLocalName())) {
        return e;
      }
    }
    throw new AssertionError("Hiányzó elem: " + name);
  }

  private static List<String> childNames(Element parent) {
    List<String> names = new ArrayList<>();
    for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
      if (n instanceof Element e) {
        names.add(e.getLocalName());
      }
    }
    return names;
  }
}
