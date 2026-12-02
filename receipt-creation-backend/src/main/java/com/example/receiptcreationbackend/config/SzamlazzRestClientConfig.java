package com.example.receiptcreationbackend.config;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * A Számlázz.hu hívásához használt HTTP kliens konfigurációja.
 *
 * <p>A kliens a projektben tárolt saját truststore-t használja (SSL bundle: {@code external.api.szamlazz.ssl-bundle}),
 * nem a JVM alapértelmezett cacerts-ét.
 */
@Configuration
public class SzamlazzRestClientConfig {

  /**
   * RestClient a Számlázz.hu Agent felé, időkorlátokkal és saját truststore-ral.
   *
   * @param builder a Spring Boot által előkonfigurált RestClient builder
   * @param sslBundles a konfigurált SSL bundle-ök
   * @param baseUrl a Számlázz.hu Agent URL-je
   * @param sslBundle a használandó SSL bundle neve
   * @param connectTimeout kapcsolódási időkorlát
   * @param readTimeout olvasási időkorlát
   * @return a Számlázz.hu RestClient
   */
  @Bean
  public RestClient szamlazzRestClient(
      RestClient.Builder builder,
      SslBundles sslBundles,
      @Value("${external.api.szamlazz.base-url}") String baseUrl,
      @Value("${external.api.szamlazz.ssl-bundle}") String sslBundle,
      @Value("${external.api.szamlazz.connect-timeout:10s}") Duration connectTimeout,
      @Value("${external.api.szamlazz.read-timeout:60s}") Duration readTimeout) {
    HttpClientSettings settings = HttpClientSettings.defaults()
        .withTimeouts(connectTimeout, readTimeout)
        .withSslBundle(sslBundles.getBundle(sslBundle));
    return builder
        .baseUrl(baseUrl)
        .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(settings))
        .build();
  }
}
