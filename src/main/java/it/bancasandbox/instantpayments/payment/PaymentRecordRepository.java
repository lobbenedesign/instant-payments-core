package it.bancasandbox.instantpayments.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecordEntity, String> {

    Optional<PaymentRecordEntity> findByEndToEndId(String endToEndId);
}
