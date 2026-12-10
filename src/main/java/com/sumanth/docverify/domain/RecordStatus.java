package com.sumanth.docverify.domain;

/** Roll-up status stored for the whole document. */
public enum RecordStatus {
    /** Every field came back VERIFIED. */
    VERIFIED,
    /** At least one field needs a human to look at it. */
    NEEDS_REVIEW
}
