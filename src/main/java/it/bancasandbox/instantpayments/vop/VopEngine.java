package it.bancasandbox.instantpayments.vop;

import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Motore di Verification of Payee: confronta il nome beneficiario dichiarato dall'ordinante
 * con il nome reale dell'intestatario dell'IBAN. Combina due metriche complementari:
 * - Jaro-Winkler sulla stringa intera, sensibile a refusi e piccole differenze di edit;
 * - token-set ratio, insensibile all'ordine delle parole ("Forniture Bianchi" vs
 *   "Bianchi Forniture") e alla presenza di token extra su un solo lato.
 * Il punteggio finale è il massimo delle due, in stile schema EPC (MATCH / CLOSE_MATCH / NO_MATCH).
 */
@Component
public class VopEngine {

    private final JaroWinklerSimilarity jaroWinkler = new JaroWinklerSimilarity();
    private final double matchThreshold;
    private final double closeMatchThreshold;

    public VopEngine(
            @Value("${instant-payments.vop.match-threshold:0.98}") double matchThreshold,
            @Value("${instant-payments.vop.close-match-threshold:0.90}") double closeMatchThreshold) {
        this.matchThreshold = matchThreshold;
        this.closeMatchThreshold = closeMatchThreshold;
    }

    public VopResult match(String requestedCreditorName, String actualAccountHolderName) {
        String normalizedRequested = NameNormalizer.normalize(requestedCreditorName);
        String normalizedActual = NameNormalizer.normalize(actualAccountHolderName);

        double score = Math.max(
                jaroWinkler.apply(normalizedRequested, normalizedActual),
                tokenSetRatio(normalizedRequested, normalizedActual));

        VopOutcome outcome;
        if (score >= matchThreshold) {
            outcome = VopOutcome.MATCH;
        } else if (score >= closeMatchThreshold) {
            outcome = VopOutcome.CLOSE_MATCH;
        } else {
            outcome = VopOutcome.NO_MATCH;
        }

        return new VopResult(outcome, score, normalizedRequested, normalizedActual);
    }

    private double tokenSetRatio(String a, String b) {
        Set<String> tokensA = tokenize(a);
        Set<String> tokensB = tokenize(b);

        Set<String> intersection = new TreeSet<>(tokensA);
        intersection.retainAll(tokensB);

        Set<String> onlyA = new TreeSet<>(tokensA);
        onlyA.removeAll(tokensB);
        Set<String> onlyB = new TreeSet<>(tokensB);
        onlyB.removeAll(tokensA);

        String base = String.join(" ", intersection);
        String withA = joinOrdered(intersection, onlyA);
        String withB = joinOrdered(intersection, onlyB);

        return Math.max(
                jaroWinkler.apply(base, withA),
                Math.max(jaroWinkler.apply(base, withB), jaroWinkler.apply(withA, withB)));
    }

    private String joinOrdered(Set<String> base, Set<String> extra) {
        Set<String> combined = new LinkedHashSet<>(base);
        combined.addAll(extra);
        return String.join(" ", combined);
    }

    private Set<String> tokenize(String normalized) {
        return new LinkedHashSet<>(Arrays.asList(normalized.split(" ")));
    }
}
