package it.bancasandbox.instantpayments.domain.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LedgerEventJpaRepository extends JpaRepository<LedgerEventEntity, UUID> {

    List<LedgerEventEntity> findByAccountIdOrderBySequenceNumberAsc(UUID accountId);
}
