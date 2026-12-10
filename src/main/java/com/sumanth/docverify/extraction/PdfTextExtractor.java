package com.sumanth.docverify.extraction;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Locale;

@Component
public class PdfTextExtractor implements DocumentTextExtractor {

    @Override
    public boolean supports(String contentType, String filename) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return "application/pdf".equalsIgnoreCase(contentType) || name.endsWith(".pdf");
    }

    @Override
    public String extract(byte[] content, String filename) {
        try (PDDocument document = PDDocument.load(content)) {
            String text = new PDFTextStripper().getText(document);
            if (text == null || text.isBlank()) {
                throw new DocumentExtractionException(
                        "No selectable text found in " + filename
                                + ". A scanned PDF is an image, so it needs an OCR step before it can be verified.");
            }
            return text;
        } catch (InvalidPasswordException e) {
            throw new DocumentExtractionException("The PDF " + filename + " is password protected, so it cannot be read.", e);
        } catch (IOException e) {
            throw new DocumentExtractionException("Could not read the PDF " + filename + ": " + e.getMessage(), e);
        }
    }
}
