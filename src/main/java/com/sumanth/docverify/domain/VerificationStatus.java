package com.sumanth.docverify.domain;

/** Per-field verdict returned to the caller. */
public enum VerificationStatus {
    /** The value is present, well formed and agrees with the expected record when one was supplied. */
    VERIFIED,
    /** The value is present but breaks a rule or contradicts the expected record. */
    MISMATCH,
    /** The value the rule asks for was not found in the document. */
    MISSING
}
