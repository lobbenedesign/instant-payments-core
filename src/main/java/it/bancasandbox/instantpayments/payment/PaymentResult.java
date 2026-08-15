package it.bancasandbox.instantpayments.payment;

public record PaymentResult(
        String endToEndId,
        PaymentStatus status,
        String vopOutcome,
        String rejectionReason
) {
    static PaymentResult from(PaymentRecordEntity entity) {
        return new PaymentResult(entity.getEndToEndId(), entity.getStatus(),
                entity.getVopOutcome(), entity.getRejectionReason());
    }
}
