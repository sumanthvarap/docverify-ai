package com.sumanth.docverify.extraction;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class PlainTextExtractor implements DocumentTextExtractor {

    @Override
    public boolean supports(String contentType, String filename) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return (contentType != null && contentType.startsWith("text/"))
                || name.endsWith(".txt")
                || name.endsWith(".csv")
                || name.endsWith(".md");
    }

    @Override
    public String extract(byte[] content, String filename) {
        String text = new String(content, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        return text;
    }
}
