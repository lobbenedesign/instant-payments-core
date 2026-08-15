package it.bancasandbox.instantpayments.api;

import it.bancasandbox.instantpayments.payment.PaymentOrchestrator;
import it.bancasandbox.instantpayments.payment.PaymentRequest;
import it.bancasandbox.instantpayments.payment.PaymentResult;
import it.bancasandbox.instantpayments.payment.PaymentSaga;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentOrchestrator orchestrator;
    private final PaymentSaga saga;

    public PaymentController(PaymentOrchestrator orchestrator, PaymentSaga saga) {
        this.orchestrator = orchestrator;
        this.saga = saga;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    public PaymentResult initiate(@Valid @RequestBody InitiatePaymentRequest request) {
        return orchestrator.initiate(new PaymentRequest(
                request.endToEndId(), request.debtorAccountId(), request.creditorAccountId(),
                request.amount(), request.currency(), request.declaredCreditorName(),
                request.actualCreditorAccountHolderName()));
    }

    @PostMapping("/{endToEndId}/compensate")
    public PaymentResult compensate(@PathVariable String endToEndId, @RequestBody CompensateRequest request) {
        return saga.compensate(endToEndId, request.reason());
    }

    public record InitiatePaymentRequest(
            @NotBlank String endToEndId,
            @NotNull UUID debtorAccountId,
            @NotNull UUID creditorAccountId,
            @NotNull @Positive BigDecimal amount,
            @NotBlank String currency,
            @NotBlank String declaredCreditorName,
            @NotBlank String actualCreditorAccountHolderName
    ) {
    }

    public record CompensateRequest(@NotBlank String reason) {
    }
}
