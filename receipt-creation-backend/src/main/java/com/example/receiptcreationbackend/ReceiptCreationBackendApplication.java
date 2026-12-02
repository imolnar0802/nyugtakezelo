package com.example.receiptcreationbackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Nyugta kezelő alkalmazás belépési pontja.
 */
@SpringBootApplication
public class ReceiptCreationBackendApplication {

  /**
   * Elindítja a Spring Boot alkalmazást.
   *
   * @param args parancssori argumentumok
   */
  public static void main(String[] args) {
    SpringApplication.run(ReceiptCreationBackendApplication.class, args);
  }

}
