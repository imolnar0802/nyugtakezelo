package com.example.receiptcreationbackend.util;

import java.nio.charset.StandardCharsets;

/**
 * Minta Számlázz.hu válaszok tesztekhez.
 */
public final class SzamlazzTestData {

  /** Sikeres xmlnyugtavalasz (2 tétel, 27% és AAM). */
  public static final String SUCCESS_RESPONSE = """
      <?xml version="1.0" encoding="UTF-8"?>
      <xmlnyugtavalasz xmlns="http://www.szamlazz.hu/xmlnyugtavalasz"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
        <sikeres>true</sikeres>
        <nyugta>
          <alap>
            <id>12345</id>
            <hivasAzonosito>call-1</hivasAzonosito>
            <nyugtaszam>NYGTA-2026-7</nyugtaszam>
            <tipus>NY</tipus>
            <stornozott>false</stornozott>
            <kelt>2026-12-02</kelt>
            <fizmod>készpénz</fizmod>
            <penznem>HUF</penznem>
            <megjegyzes>Köszönjük</megjegyzes>
            <teszt>true</teszt>
          </alap>
          <tetelek>
            <tetel>
              <megnevezes>Kávé</megnevezes>
              <nettoEgysegar>450.0</nettoEgysegar>
              <mennyiseg>2.0</mennyiseg>
              <mennyisegiEgyseg>db</mennyisegiEgyseg>
              <netto>900.0</netto>
              <afakulcs>27.0</afakulcs>
              <afa>243.0</afa>
              <brutto>1143.0</brutto>
            </tetel>
            <tetel>
              <megnevezes>Szatyor</megnevezes>
              <nettoEgysegar>50.0</nettoEgysegar>
              <mennyiseg>1.0</mennyiseg>
              <mennyisegiEgyseg>db</mennyisegiEgyseg>
              <netto>50.0</netto>
              <afatipus>AAM</afatipus>
              <afakulcs>0.0</afakulcs>
              <afa>0.0</afa>
              <brutto>50.0</brutto>
            </tetel>
          </tetelek>
          <osszegek>
            <afakulcsossz>
              <afakulcs>27.0</afakulcs>
              <netto>900.0</netto>
              <afa>243.0</afa>
              <brutto>1143.0</brutto>
            </afakulcsossz>
            <afakulcsossz>
              <afatipus>AAM</afatipus>
              <afakulcs>0.0</afakulcs>
              <netto>50.0</netto>
              <afa>0.0</afa>
              <brutto>50.0</brutto>
            </afakulcsossz>
            <totalossz>
              <netto>950.0</netto>
              <afa>243.0</afa>
              <brutto>1193.0</brutto>
            </totalossz>
          </osszegek>
        </nyugta>
      </xmlnyugtavalasz>
      """.strip();

  private SzamlazzTestData() {
  }

  /**
   * A sikeres válasz bájtként.
   *
   * @return UTF-8 bájtok
   */
  public static byte[] successBytes() {
    return SUCCESS_RESPONSE.getBytes(StandardCharsets.UTF_8);
  }
}
