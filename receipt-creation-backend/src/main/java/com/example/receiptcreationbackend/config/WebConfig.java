package com.example.receiptcreationbackend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web konfiguráció: CORS engedélyezése a frontend számára.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

  private final String[] allowedOrigins;

  /**
   * Létrehozza a konfigurációt.
   *
   * @param allowedOrigins engedélyezett originek (vesszővel elválasztva)
   */
  public WebConfig(@Value("${app.cors.allowed-origins:}") String[] allowedOrigins) {
    this.allowedOrigins = allowedOrigins;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    if (allowedOrigins.length > 0) {
      registry.addMapping("/api/**")
          .allowedOrigins(allowedOrigins)
          .allowedMethods("GET", "POST", "OPTIONS");
    }
  }
}
