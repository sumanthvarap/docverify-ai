package com.sumanth.docverify.extraction;

/**
 * Turns a file into plain text.
 *
 * <p>This is the seam for adding new formats. OCR for scanned images or phone
 * photos would be one more implementation of this interface and nothing else in
 * the application would change.</p>
 */
public interface DocumentTextExtractor {

    boolean supports(String contentType, String filename);

    String extract(byte[] content, String filename);
}
