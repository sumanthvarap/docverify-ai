package com.sumanth.docverify.llm;

/** The model call itself failed: no key, network, rate limit, server error. */
public class LlmException extends RuntimeException {

    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
