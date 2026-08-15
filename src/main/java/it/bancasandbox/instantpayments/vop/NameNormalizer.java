package it.bancasandbox.instantpayments.vop;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Normalizza una ragione sociale/nome per il confronto VoP: rimuove forme giuridiche
 * (S.p.A., S.r.l., & C., ecc.), diacritici e punteggiatura, uniforma la spaziatura.
 * Senza questo passaggio "Bianchi Forniture S.p.A." e "BIANCHI FORNITURE SPA" verrebbero
 * scorati come dissimili da una semplice distanza di edit.
 */
public final class NameNormalizer {

    private static final List<String> LEGAL_FORMS = List.of(
            "S\\.?P\\.?A\\.?", "S\\.?R\\.?L\\.?", "S\\.?A\\.?P\\.?A\\.?", "S\\.?N\\.?C\\.?",
            "S\\.?A\\.?S\\.?", "S\\.?S\\.?", "SOCIETA\\s+COOPERATIVA", "COOP",
            "& C\\.?", "E C\\.?", "\\bSOCIETA\\b"
    );

    private static final Pattern LEGAL_FORM_PATTERN = Pattern.compile(
            "\\b(" + String.join("|", LEGAL_FORMS) + ")\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^A-Z0-9 ]");
    private static final Pattern MULTIPLE_SPACES = Pattern.compile(" +");

    private NameNormalizer() {
    }

    public static String normalize(String rawName) {
        if (rawName == null) {
            return "";
        }
        String noDiacritics = Normalizer.normalize(rawName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String upper = noDiacritics.toUpperCase();
        String withoutLegalForm = LEGAL_FORM_PATTERN.matcher(upper).replaceAll(" ");
        String alphanumericOnly = NON_ALPHANUMERIC.matcher(withoutLegalForm).replaceAll(" ");
        return MULTIPLE_SPACES.matcher(alphanumericOnly).replaceAll(" ").trim();
    }
}
