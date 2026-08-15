package it.bancasandbox.instantpayments.iso20022;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

import static it.bancasandbox.instantpayments.iso20022.Iso20022Xml.*;

@Component
public class Pacs002Parser {

    public Pacs002Message parse(String xml) {
        Element document = Iso20022Xml.parse(xml).getDocumentElement();
        Element rpt = requireChild(document, "FIToFIPmtStsRpt");

        Element grpHdr = requireChild(rpt, "GrpHdr");
        String messageId = text(grpHdr, "MsgId");

        Element txInfAndSts = requireChild(rpt, "TxInfAndSts");
        String originalInstructionId = optionalText(txInfAndSts, "OrgnlInstrId").orElse(null);
        String originalEndToEndId = text(txInfAndSts, "OrgnlEndToEndId");
        String originalTransactionId = text(txInfAndSts, "OrgnlTxId");
        Pacs002Message.TransactionStatus status =
                Pacs002Message.TransactionStatus.valueOf(text(txInfAndSts, "TxSts"));

        String reasonCode = optionalPath(txInfAndSts, "StsRsnInf", "Rsn")
                .flatMap(rsn -> optionalText(rsn, "Cd"))
                .orElse(null);

        return new Pacs002Message(messageId, originalInstructionId, originalEndToEndId,
                originalTransactionId, status, reasonCode);
    }
}
