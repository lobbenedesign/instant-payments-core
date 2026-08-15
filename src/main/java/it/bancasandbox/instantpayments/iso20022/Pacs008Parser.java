package it.bancasandbox.instantpayments.iso20022;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.time.LocalDate;

import static it.bancasandbox.instantpayments.iso20022.Iso20022Xml.*;

@Component
public class Pacs008Parser {

    public Pacs008Message parse(String xml) {
        Element document = Iso20022Xml.parse(xml).getDocumentElement();
        Element fiToFi = requireChild(document, "FIToFICstmrCdtTrf");

        Element grpHdr = requireChild(fiToFi, "GrpHdr");
        String messageId = text(grpHdr, "MsgId");

        Element cdtTrfTxInf = requireChild(fiToFi, "CdtTrfTxInf");
        Element pmtId = requireChild(cdtTrfTxInf, "PmtId");
        String instructionId = optionalText(pmtId, "InstrId").orElse(null);
        String endToEndId = text(pmtId, "EndToEndId");
        String transactionId = text(pmtId, "TxId");

        Element amtEl = requireChild(cdtTrfTxInf, "IntrBkSttlmAmt");
        BigDecimal amount = new BigDecimal(amtEl.getTextContent().trim());
        String currency = amtEl.getAttribute("Ccy");

        LocalDate settlementDate = LocalDate.parse(text(cdtTrfTxInf, "IntrBkSttlmDt"));

        String debtorName = text(path(cdtTrfTxInf, "Dbtr"), "Nm");
        String debtorIban = text(path(cdtTrfTxInf, "DbtrAcct", "Id"), "IBAN");
        String debtorAgentBic = text(path(cdtTrfTxInf, "DbtrAgt", "FinInstnId"), "BICFI");
        String creditorAgentBic = text(path(cdtTrfTxInf, "CdtrAgt", "FinInstnId"), "BICFI");
        String creditorName = text(path(cdtTrfTxInf, "Cdtr"), "Nm");
        String creditorIban = text(path(cdtTrfTxInf, "CdtrAcct", "Id"), "IBAN");

        return new Pacs008Message(messageId, instructionId, endToEndId, transactionId,
                amount, currency, settlementDate, debtorName, debtorIban, debtorAgentBic,
                creditorAgentBic, creditorName, creditorIban);
    }
}
