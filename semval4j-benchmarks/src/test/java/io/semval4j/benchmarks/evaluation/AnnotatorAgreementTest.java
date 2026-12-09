package io.semval4j.benchmarks.evaluation;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnnotatorAgreementTest {

    @Test
    void cohenKappaMatchesAHandComputedExample() {
        // 10 items: A = 6 VALID / 4 INVALID, B = 5 VALID / 5 INVALID.
        Map<String, String> a = Map.of("1", "VALID", "2", "VALID", "3", "VALID", "4", "VALID", "5", "VALID",
                "6", "VALID", "7", "INVALID", "8", "INVALID", "9", "INVALID", "10", "INVALID");
        Map<String, String> b = Map.of("1", "VALID", "2", "VALID", "3", "VALID", "4", "VALID", "5", "INVALID",
                "6", "INVALID", "7", "INVALID", "8", "INVALID", "9", "INVALID", "10", "VALID");
        AnnotatorAgreement.Agreement agreement = AnnotatorAgreement.cohen(a, b);
        // observed 0.7 (7 agreements); expected 0.6*0.5 + 0.4*0.5 = 0.5; kappa = 0.4
        assertEquals(10, agreement.compared());
        assertEquals(0.7, agreement.rawAgreement(), 1e-12);
        assertEquals(0.4, agreement.kappa(), 1e-12);
        assertEquals(3, agreement.disagreements().size());
    }

    @Test
    void csvParserHandlesQuotedJsonAndCrLf() {
        List<List<String>> rows = AnnotatorAgreement.parseCsv(
                "id,input,reviewer_label\r\nc001,\"{\"\"rating\"\":5,\"\"comment\"\":\"\"a, b\"\"}\",VALID\r\n");
        assertEquals(2, rows.size());
        assertEquals("{\"rating\":5,\"comment\":\"a, b\"}", rows.get(1).get(1));
        assertEquals("VALID", rows.get(1).get(2));
    }

    @Test
    void reviewSheetHasEveryCaseAndNoDraftLabel() throws Exception {
        java.nio.file.Path sheet = java.nio.file.Path.of(AnnotatorAgreementTest.class
                .getResource("/datasets/review/review-sheet-v1.csv").toURI());
        List<List<String>> rows = AnnotatorAgreement.parseCsv(java.nio.file.Files.readString(sheet));
        assertEquals(List.of("id", "domain", "question", "input", "reviewer_label", "notes"), rows.get(0));
        assertEquals(48, rows.size());
        assertEquals(0, AnnotatorAgreement.readLabels(sheet).size(), "the sheet must be blank");
    }
}
