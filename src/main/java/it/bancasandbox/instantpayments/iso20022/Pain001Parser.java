package it.bancasandbox.instantpayments.iso20022;

import org.w3c.dom.Element;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static it.bancasandbox.instantpayments.iso20022.Iso20022Xml.*;

@Component
public class Pain001Parser {

    public Pain001Message parse(String xml) {
        Element document = Iso20022Xml.parse(xml).getDocumentElement();
        Element cstmrCdtTrfInitn = requireChild(document, "CstmrCdtTrfInitn");

        Element grpHdr = requireChild(cstmrCdtTrfInitn, "GrpHdr");
        String messageId = text(grpHdr, "MsgId");
        String initiatingParty = text(path(grpHdr, "InitgPty"), "Nm");

        Element pmtInf = requireChild(cstmrCdtTrfInitn, "PmtInf");
        String debtorName = text(path(pmtInf, "Dbtr"), "Nm");
        String debtorIban = text(path(pmtInf, "DbtrAcct", "Id"), "IBAN");
        String debtorAgentBic = optionalPath(pmtInf, "DbtrAgt", "FinInstnId")
                .flatMap(e -> optionalText(e, "BICFI"))
                .orElse(null);
        LocalDate execDate = LocalDate.parse(text(path(pmtInf, "ReqdExctnDt"), "Dt"));

        List<Pain001Message.CreditTransferInstruction> instructions = children(pmtInf, "CdtTrfTxInf").stream()
                .map(this::parseInstruction)
                .toList();

        if (instructions.isEmpty()) {
            throw new Iso20022ParseException("pain.001 senza CdtTrfTxInf: nessuna istruzione di pagamento");
        }

        return new Pain001Message(messageId, initiatingParty, debtorName, debtorIban,
                debtorAgentBic, execDate, instructions);
    }

    private Pain001Message.CreditTransferInstruction parseInstruction(Element cdtTrfTxInf) {
        String endToEndId = text(path(cdtTrfTxInf, "PmtId"), "EndToEndId");

        Element amtEl = requireChild(path(cdtTrfTxInf, "Amt"), "InstdAmt");
        BigDecimal amount = new BigDecimal(amtEl.getTextContent().trim());
        String currency = amtEl.getAttribute("Ccy");
        if (currency.isBlank()) {
            throw new Iso20022ParseException("InstdAmt senza attributo Ccy in " + endToEndId);
        }

        String creditorAgentBic = optionalPath(cdtTrfTxInf, "CdtrAgt", "FinInstnId")
                .flatMap(e -> optionalText(e, "BICFI"))
                .orElse(null);
        String creditorName = text(path(cdtTrfTxInf, "Cdtr"), "Nm");
        String creditorIban = text(path(cdtTrfTxInf, "CdtrAcct", "Id"), "IBAN");
        String remittance = optionalPath(cdtTrfTxInf, "RmtInf")
                .flatMap(e -> optionalText(e, "Ustrd"))
                .orElse(null);

        return new Pain001Message.CreditTransferInstruction(
                endToEndId, amount, currency, creditorAgentBic, creditorName, creditorIban, remittance);
    }
}
