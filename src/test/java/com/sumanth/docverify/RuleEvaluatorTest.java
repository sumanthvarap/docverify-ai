package com.sumanth.docverify;

import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.domain.VerificationStatus;
import com.sumanth.docverify.rules.RuleEvaluator;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEvaluatorTest {

    private final RuleEvaluator evaluator = new RuleEvaluator();

    private Map<String, String> completeDocument() {
        Map<String, String> values = new HashMap<>();
        values.put("fullName", "Sumanth Varap");
        values.put("email", "sumanthvarap18@gmail.com");
        values.put("phone", "9876543210");
        values.put("documentNumber", "AB-1234567");
        values.put("dateOfBirth", "2002-05-19");
        values.put("expiryDate", "2030-12-31");
        values.put("address", "12 MG Road, Hyderabad, Telangana 500001");
        return values;
    }

    @Test
    void verifiesAWellFormedDocument() {
        List<FieldResult> results = evaluator.evaluate(completeDocument(), Map.of());

        assertThat(results).hasSize(7);
        assertThat(results).allMatch(result -> result.status() == VerificationStatus.VERIFIED);
    }

    @Test
    void flagsABadEmailAndAMissingRequiredField() {
        Map<String, String> values = completeDocument();
        values.put("email", "sumanth.at.gmail");
        values.remove("documentNumber");

        List<FieldResult> results = evaluator.evaluate(values, Map.of());

        assertThat(find(results, "email").status()).isEqualTo(VerificationStatus.MISMATCH);
        assertThat(find(results, "documentNumber").status()).isEqualTo(VerificationStatus.MISSING);
        assertThat(find(results, "phone").status()).isEqualTo(VerificationStatus.VERIFIED);
    }

    @Test
    void flagsAValueThatContradictsTheExpectedRecord() {
        Map<String, String> expected = Map.of("email", "someone.else@example.com");

        List<FieldResult> results = evaluator.evaluate(completeDocument(), expected);

        FieldResult email = find(results, "email");
        assertThat(email.status()).isEqualTo(VerificationStatus.MISMATCH);
        assertThat(email.expectedValue()).isEqualTo("someone.else@example.com");
        assertThat(email.reason()).contains("someone.else@example.com");
    }

    @Test
    void flagsAnExpiredDocumentAndAnImpossibleBirthDate() {
        Map<String, String> values = completeDocument();
        values.put("expiryDate", "2020-01-01");
        values.put("dateOfBirth", "2024-01-01");

        List<FieldResult> results = evaluator.evaluate(values, Map.of());

        assertThat(find(results, "expiryDate").status()).isEqualTo(VerificationStatus.MISMATCH);
        assertThat(find(results, "dateOfBirth").status()).isEqualTo(VerificationStatus.MISMATCH);
    }

    private FieldResult find(List<FieldResult> results, String field) {
        return results.stream()
                .filter(result -> result.field().equals(field))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No verdict for " + field));
    }
}
