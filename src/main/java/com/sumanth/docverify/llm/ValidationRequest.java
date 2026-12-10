package com.sumanth.docverify.llm;

import com.sumanth.docverify.rules.FieldRule;

import java.util.List;
import java.util.Map;

/**
 * Everything one validation call needs, and nothing else.
 * A record keeps it immutable, so a client cannot quietly change the input.
 */
public record ValidationRequest(
        String documentText,
        Map<String, String> extracted,
        Map<String, String> expected,
        List<FieldRule> rules) {
}
