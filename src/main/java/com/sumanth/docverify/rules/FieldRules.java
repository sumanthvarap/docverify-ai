package com.sumanth.docverify.rules;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** The rule set for an identity or KYC style document. */
public final class FieldRules {

    private static final List<FieldRule> RULES = List.of(
            FieldRule.of("fullName", true,
                    "^[A-Za-z][A-Za-z .'-]{2,59}$",
                    "full name in Latin letters, 3 to 60 characters, letters spaces and hyphens only"),
            FieldRule.of("email", true,
                    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                    "one valid email address of the form name@domain.tld"),
            FieldRule.of("phone", true,
                    "^[0-9]{10,15}$",
                    "phone number as 10 to 15 digits with no spaces or symbols"),
            FieldRule.of("documentNumber", true,
                    "^[A-Z0-9][A-Z0-9-]{5,19}$",
                    "document number as 6 to 20 uppercase letters, digits or hyphens"),
            new FieldRule("dateOfBirth", false,
                    "^\\d{4}-\\d{2}-\\d{2}$",
                    "date of birth as yyyy-MM-dd, in the past, for a person aged 16 to 100",
                    FieldRules::isPlausibleBirthDate,
                    "date of birth must be a real past date for someone aged 16 to 100"),
            new FieldRule("expiryDate", false,
                    "^\\d{4}-\\d{2}-\\d{2}$",
                    "expiry date as yyyy-MM-dd and after today, because an expired document is not valid",
                    FieldRules::isFutureDate,
                    "expiry date must be a real date after today"),
            FieldRule.of("address", false,
                    "^.{10,200}$",
                    "address as 10 to 200 characters"));

    private FieldRules() {
    }

    public static List<FieldRule> all() {
        return RULES;
    }

    static boolean isPlausibleBirthDate(String value) {
        try {
            LocalDate date = LocalDate.parse(value);
            LocalDate today = LocalDate.now();
            return date.isBefore(today.minusYears(16)) && date.isAfter(today.minusYears(100));
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    static boolean isFutureDate(String value) {
        try {
            return LocalDate.parse(value).isAfter(LocalDate.now());
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
