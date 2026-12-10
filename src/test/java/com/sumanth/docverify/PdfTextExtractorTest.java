package com.sumanth.docverify;

import com.sumanth.docverify.extraction.DocumentExtractionException;
import com.sumanth.docverify.extraction.PdfTextExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfTextExtractorTest {

    private final PdfTextExtractor extractor = new PdfTextExtractor();

    @Test
    void readsTextOutOfARealPdf() throws Exception {
        byte[] pdf = pdfWith("Full Name: Sumanth Varap");

        assertThat(extractor.supports("application/pdf", "id-card.pdf")).isTrue();
        assertThat(extractor.extract(pdf, "id-card.pdf")).contains("Sumanth Varap");
    }

    @Test
    void rejectsSomethingThatIsNotAPdf() {
        assertThatThrownBy(() -> extractor.extract("not a pdf".getBytes(), "broken.pdf"))
                .isInstanceOf(DocumentExtractionException.class);
    }

    private byte[] pdfWith(String line) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(50, 700);
                content.showText(line);
                content.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }
}
