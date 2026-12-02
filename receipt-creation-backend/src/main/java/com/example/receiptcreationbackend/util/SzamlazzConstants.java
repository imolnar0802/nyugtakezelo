package com.example.receiptcreationbackend.util;

/**
 * Számlázz.hu Agent konstansok.
 */
public final class SzamlazzConstants {

  /** A multipart fájl mező neve nyugta létrehozásakor. */
  public static final String RECEIPT_CREATE_FILE_FIELD = "action-szamla_agent_nyugta_create";

  /** Kérés XML namespace. */
  public static final String RECEIPT_CREATE_NAMESPACE = "http://www.szamlazz.hu/xmlnyugtacreate";

  /** Kérés XML schemaLocation. */
  public static final String RECEIPT_CREATE_SCHEMA_LOCATION =
      "http://www.szamlazz.hu/xmlnyugtacreate https://www.szamlazz.hu/szamla/docs/xsds/nyugtacreate/xmlnyugtacreate.xsd";

  /** Válasz XML gyökérelem. */
  public static final String RECEIPT_RESPONSE_ROOT = "xmlnyugtavalasz";

  /** Számlázz.hu hibakód: a hivasAzonosito már létezik a szerveren. */
  public static final int ERROR_DUPLICATE_CALL_ID = 338;

  private SzamlazzConstants() {
  }
}
