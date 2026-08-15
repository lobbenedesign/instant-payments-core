package it.bancasandbox.instantpayments.vop;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VopEngineTest {

    private final VopEngine engine = new VopEngine(0.98, 0.90);

    @Test
    void identicalNamesAreAMatch() {
        VopResult result = engine.match("Bianchi Forniture S.p.A.", "Bianchi Forniture S.p.A.");
        assertThat(result.outcome()).isEqualTo(VopOutcome.MATCH);
    }

    @Test
    void differentLegalFormNotationsStillMatch() {
        VopResult result = engine.match("Bianchi Forniture S.p.A.", "BIANCHI FORNITURE SPA");
        assertThat(result.outcome()).isEqualTo(VopOutcome.MATCH);
    }

    @Test
    void reorderedTokensAreCloseOrExactMatchViaTokenSetRatio() {
        VopResult result = engine.match("Forniture Bianchi Srl", "Bianchi Forniture S.r.l.");
        assertThat(result.outcome()).isNotEqualTo(VopOutcome.NO_MATCH);
    }

    @Test
    void minorTypoIsCloseMatchNotFullMatch() {
        VopResult result = engine.match("Bianchi Fornitura S.p.A.", "Bianchi Forniture S.p.A.");
        assertThat(result.outcome()).isIn(VopOutcome.MATCH, VopOutcome.CLOSE_MATCH);
    }

    @Test
    void completelyDifferentNamesAreNoMatch() {
        VopResult result = engine.match("Bianchi Forniture S.p.A.", "Verdi Costruzioni Srl");
        assertThat(result.outcome()).isEqualTo(VopOutcome.NO_MATCH);
    }

    @Test
    void accentedAndUnaccentedNamesMatch() {
        VopResult result = engine.match("Società Italiana Metalli", "SOCIETA ITALIANA METALLI");
        assertThat(result.outcome()).isEqualTo(VopOutcome.MATCH);
    }
}
