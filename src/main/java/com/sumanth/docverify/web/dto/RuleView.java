package com.sumanth.docverify.web.dto;

import com.sumanth.docverify.rules.FieldRule;

/** Lets the page show exactly which checks are applied. */
public record RuleView(String field, boolean required, String ruleText) {

    public static RuleView from(FieldRule rule) {
        return new RuleView(rule.field(), rule.required(), rule.ruleText());
    }
}
