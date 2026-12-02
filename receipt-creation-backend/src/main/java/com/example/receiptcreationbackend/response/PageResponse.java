package com.example.receiptcreationbackend.response;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * Lapozott lista válasz.
 *
 * @param content az aktuális oldal elemei
 * @param page az oldal sorszáma (0-tól)
 * @param size oldalméret
 * @param totalElements az összes elem száma
 * @param totalPages az oldalak száma
 * @param <T> elemtípus
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

  /**
   * Spring Data oldalból készít választ, az elemeket átalakítva.
   *
   * @param source a forrás oldal
   * @param mapper elem átalakító
   * @param <S> forrás elemtípus
   * @param <T> cél elemtípus
   * @return a lapozott válasz
   */
  public static <S, T> PageResponse<T> of(Page<S> source, Function<S, T> mapper) {
    return new PageResponse<>(source.getContent().stream().map(mapper).toList(), source.getNumber(), source.getSize(),
        source.getTotalElements(), source.getTotalPages());
  }
}
