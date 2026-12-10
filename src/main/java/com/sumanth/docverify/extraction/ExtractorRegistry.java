package com.sumanth.docverify.extraction;

import org.springframework.stereotype.Component;

import java.util.List;

/** Picks the first extractor that claims the file. */
@Component
public class ExtractorRegistry {

    private final List<DocumentTextExtractor> extractors;

    public ExtractorRegistry(List<DocumentTextExtractor> extractors) {
        this.extractors = List.copyOf(extractors);
    }

    public String extract(byte[] content, String contentType, String filename) {
        return extractors.stream()
                .filter(extractor -> extractor.supports(contentType, filename))
                .findFirst()
                .orElseThrow(() -> new UnsupportedDocumentTypeException(
                        "Unsupported document type. Supported: .txt, .csv, .md, .pdf"))
                .extract(content, filename);
    }
}
