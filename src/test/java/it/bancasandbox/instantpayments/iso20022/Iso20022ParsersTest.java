package it.bancasandbox.instantpayments.iso20022;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Golden test: i parser devono estrarre esattamente i campi presenti nei messaggi campione,
 * fedeli alla struttura reale di pain.001.001.09 / pacs.008.001.08 / pacs.002.001.10.
 */
class Iso20022ParsersTest {

    private String fixture(String name) {
        try (InputStream in = getClass().getResourceAsStream("/iso20022/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Fixture non trovata: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void parsesPain001CreditTransferInitiation() {
        Pain001Message message = new Pain001Parser().parse(fixture("pain001-sample.xml"));

        assertThat(message.messageId()).isEqualTo("BANCASANDBOX-PAIN001-0001");
        assertThat(message.debtorName()).isEqualTo("Rossi Costruzioni Srl");
        assertThat(message.debtorIban()).isEqualTo("IT60X0542811101000000123456");
        assertThat(message.debtorAgentBic()).isEqualTo("BCITITMM");
        assertThat(message.requestedExecutionDate()).isEqualTo(LocalDate.of(2026, 8, 15));
        assertThat(message.instructions()).hasSize(1);

        Pain001Message.CreditTransferInstruction instruction = message.instructions().get(0);
        assertThat(instruction.endToEndId()).isEqualTo("E2E-INV-2026-00842");
        assertThat(instruction.amount()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(instruction.currency()).isEqualTo("EUR");
        assertThat(instruction.creditorName()).isEqualTo("Bianchi Forniture S.p.A.");
        assertThat(instruction.creditorIban()).isEqualTo("IT28W8000000292100645211151");
        assertThat(instruction.remittanceInformation()).isEqualTo("Saldo fattura 2026-00842");
    }

    @Test
    void parsesPacs008InterbankCreditTransfer() {
        Pacs008Message message = new Pacs008Parser().parse(fixture("pacs008-sample.xml"));

        assertThat(message.messageId()).isEqualTo("BANCASANDBOX-PACS008-0001");
        assertThat(message.endToEndId()).isEqualTo("E2E-INV-2026-00842");
        assertThat(message.transactionId()).isEqualTo("TX-0001");
        assertThat(message.settlementAmount()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(message.currency()).isEqualTo("EUR");
        assertThat(message.debtorAgentBic()).isEqualTo("BCITITMM");
        assertThat(message.creditorAgentBic()).isEqualTo("UNCRITMM");
        assertThat(message.creditorIban()).isEqualTo("IT28W8000000292100645211151");
    }

    @Test
    void parsesPacs002AcceptedStatus() {
        Pacs002Message status = new Pacs002Parser().parse(fixture("pacs002-accepted-sample.xml"));

        assertThat(status.originalEndToEndId()).isEqualTo("E2E-INV-2026-00842");
        assertThat(status.transactionStatus()).isEqualTo(Pacs002Message.TransactionStatus.ACSC);
        assertThat(status.reasonCode()).isNull();
    }

    @Test
    void parsesPacs002RejectedStatusWithReasonCode() {
        Pacs002Message status = new Pacs002Parser().parse(fixture("pacs002-rejected-sample.xml"));

        assertThat(status.transactionStatus()).isEqualTo(Pacs002Message.TransactionStatus.RJCT);
        assertThat(status.reasonCode()).isEqualTo("AC04");
    }

    @Test
    void rejectsPain001MissingMandatoryElement() {
        String broken = fixture("pain001-sample.xml").replace("<IBAN>IT60X0542811101000000123456</IBAN>", "");

        assertThatThrownBy(() -> new Pain001Parser().parse(broken))
                .isInstanceOf(Iso20022ParseException.class)
                .hasMessageContaining("IBAN");
    }
}
