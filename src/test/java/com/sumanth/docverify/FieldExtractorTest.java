package com.sumanth.docverify;

import com.sumanth.docverify.extraction.FieldExtractor;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FieldExtractorTest {

    private final FieldExtractor extractor = new FieldExtractor();

    @Test
    void readsLabelledFieldsAndNormalisesTheValues() {
        String document = """
                Full Name: Sumanth Varap
                Email: Sumanth.Varap18@Gmail.com
                Phone: +91 98765 43210
                Document No: AB-1234567
                Date of Birth: 19/05/2002
                Valid Until: 31/12/2030
                Address: 12 MG Road, Hyderabad, Telangana 500001
                """;

        Map<String, String> fields = extractor.extract(document);

        assertThat(fields)
                .containsEntry("fullName", "Sumanth Varap")
                .containsEntry("email", "sumanth.varap18@gmail.com")
                .containsEntry("phone", "9876543210")
                .containsEntry("documentNumber", "AB-1234567")
                .containsEntry("dateOfBirth", "2002-05-19")
                .containsEntry("expiryDate", "2030-12-31");
        assertThat(fields.get("address")).contains("Hyderabad");
    }

    @Test
    void fallsBackToAnEmailAndPhoneAnywhereInTheText() {
        Map<String, String> fields = extractor.extract("""
                Identity card
                Contact the holder on 9876543210 or sumanth@example.com for questions.
                """);

        assertThat(fields).containsEntry("email", "sumanth@example.com")
                .containsEntry("phone", "9876543210");
    }

    @Test
    void returnsNothingForBlankText() {
        assertThat(extractor.extract("   ")).isEmpty();
        assertThat(extractor.extract(null)).isEmpty();
    }
}
