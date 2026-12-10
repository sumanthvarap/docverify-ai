package com.sumanth.docverify.extraction;

/** The file was readable but no usable text could be pulled out of it. */
public class DocumentExtractionException extends RuntimeException {

    public DocumentExtractionException(String message) {
        super(message);
    }

    public DocumentExtractionException(String message, Throwable cause) {
        super(message, cause);
    }
}
