package com.example.receiptcreationbackend.config;

import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ModelMapper bean konfiguráció az entitás, DTO és response osztályok közötti mappinghez.
 */
@Configuration
public class ModelMapperConfig {

  /**
   * ModelMapper bean szigorú (STRICT) egyeztetéssel, hogy csak az azonos nevű mezők legyenek összerendelve.
   *
   * @return a konfigurált ModelMapper
   */
  @Bean
  public ModelMapper modelMapper() {
    ModelMapper modelMapper = new ModelMapper();
    modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
    return modelMapper;
  }
}
