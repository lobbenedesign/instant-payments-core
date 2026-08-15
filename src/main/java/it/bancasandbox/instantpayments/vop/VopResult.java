package it.bancasandbox.instantpayments.vop;

public record VopResult(
        VopOutcome outcome,
        double score,
        String normalizedRequestedName,
        String normalizedActualName
) {
}
