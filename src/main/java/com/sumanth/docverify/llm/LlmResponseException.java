package com.sumanth.docverify.llm;

/** The model answered, but not with the JSON shape we asked for. */
public class LlmResponseException extends LlmException {

    public LlmResponseException(String message) {
        super(message);
    }

    public LlmResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
