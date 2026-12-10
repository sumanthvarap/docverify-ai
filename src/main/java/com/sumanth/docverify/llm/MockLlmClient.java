package com.sumanth.docverify.llm;

import com.sumanth.docverify.domain.FieldResult;
import com.sumanth.docverify.rules.RuleEvaluator;

import java.util.List;

/**
 * Runs with no API key and no network.
 *
 * <p>It answers with the same {@link FieldResult} shape as a real model by
 * delegating to the rule engine, so the verdicts track the actual document
 * instead of being random text. That is what makes the demo honest: with a key
 * the model judges, without one the rules judge, and the JSON is identical.</p>
 */
public class MockLlmClient implements LlmClient {

    private final RuleEvaluator ruleEvaluator;

    public MockLlmClient(RuleEvaluator ruleEvaluator) {
        this.ruleEvaluator = ruleEvaluator;
    }

    @Override
    public String providerName() {
        return "mock";
    }

    @Override
    public List<FieldResult> validate(ValidationRequest request) {
        return ruleEvaluator.evaluate(request.extracted(), request.expected());
    }
}
