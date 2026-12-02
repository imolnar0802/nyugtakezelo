package com.example.receiptcreationbackend.repository;

import com.example.receiptcreationbackend.entity.Receipt;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Nyugta repository.
 */
public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

  /**
   * Nyugta tételekkel és ÁFA összesítővel együtt.
   *
   * @param id nyugta azonosító
   * @return a nyugta, ha létezik
   */
  @EntityGraph(attributePaths = {"items", "vatSummaries"})
  Optional<Receipt> findWithItemsById(Long id);

  /**
   * Nyugta keresése hívásazonosító (idempotencia kulcs) alapján.
   *
   * @param callId hívásazonosító
   * @return a nyugta, ha létezik
   */
  Optional<Receipt> findByCallId(String callId);
}
