package com.sumanth.docverify.extraction;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pulls candidate field values out of the document text.
 *
 * <p>Deliberately simple and deterministic: it reads "Label: value" lines and
 * maps the labels onto our canonical field names, with a couple of fallbacks for
 * an email address, a phone number and a name in the first line. A real
 * verification desk would replace this with OCR plus a document-specific
 * parser; the rest of the pipeline does not care where the values came from,
 * which is why extraction is its own class.</p>
 */
@Component
public class FieldExtractor {

    /** "Full Name : Sumanth Varap" */
    private static final Pattern LABELLED_LINE =
            Pattern.compile("^\\s*([A-Za-z][A-Za-z ./_-]{0,39}?)\\s*[:\\-]\\s*(.+?)\\s*$");

    private static final Pattern EMAIL =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{10,15}");

    private static final Pattern NAME_LIKE = Pattern.compile("^[A-Za-z][A-Za-z .'-]{2,59}$");

    private static final Map<String, String> LABEL_ALIASES = buildAliases();

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ROOT),
            DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ROOT),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ROOT),
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ROOT));

    private static Map<String, String> buildAliases() {
        Map<String, String> aliases = new HashMap<>();
        put(aliases, "fullName", "fullname", "name", "full name", "customer name", "holder name");
        put(aliases, "email", "email", "e-mail", "email address", "mail");
        put(aliases, "phone", "phone", "phone number", "mobile", "mobile number", "contact", "contact number");
        put(aliases, "documentNumber", "documentnumber", "document no", "document number", "doc no",
                "id number", "id no", "passport number", "aadhaar number", "aadhar number", "pan");
        put(aliases, "dateOfBirth", "dob", "date of birth", "birth date", "dateofbirth");
        put(aliases, "expiryDate", "expiry", "expiry date", "expirydate", "valid until", "valid till");
        put(aliases, "address", "address", "residential address", "permanent address");
        return Map.copyOf(aliases);
    }

    private static void put(Map<String, String> target, String field, String... labels) {
        for (String label : labels) {
            target.put(normaliseLabel(label), field);
        }
    }

    private static String normaliseLabel(String label) {
        return label.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    public Map<String, String> extract(String text) {
        Map<String, String> found = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return found;
        }
        String[] lines = text.split("\\R");
        for (String line : lines) {
            Matcher matcher = LABELLED_LINE.matcher(line);
            if (!matcher.matches()) {
                continue;
            }
            String field = LABEL_ALIASES.get(normaliseLabel(matcher.group(1)));
            if (field == null || found.containsKey(field)) {
                continue;
            }
            String value = clean(matcher.group(2));
            if (!value.isEmpty()) {
                found.put(field, value);
            }
        }
        applyFallbacks(text, lines, found);
        return normalise(found);
    }

    private void applyFallbacks(String text, String[] lines, Map<String, String> found) {
        if (!found.containsKey("email")) {
            Matcher email = EMAIL.matcher(text);
            if (email.find()) {
                found.put("email", email.group());
            }
        }
        if (!found.containsKey("phone")) {
            Matcher phone = PHONE.matcher(text);
            if (phone.find()) {
                found.put("phone", phone.group());
            }
        }
        if (!found.containsKey("fullName")) {
            for (String line : lines) {
                String candidate = clean(line);
                if (NAME_LIKE.matcher(candidate).matches() && !candidate.contains(":")) {
                    found.put("fullName", candidate);
                    break;
                }
            }
        }
    }

    private Map<String, String> normalise(Map<String, String> raw) {
        Map<String, String> normalised = new LinkedHashMap<>();
        raw.forEach((field, value) -> {
            switch (field) {
                case "phone" -> normalised.put(field, normalisePhone(value));
                case "dateOfBirth", "expiryDate" -> normalised.put(field, normaliseDate(value));
                case "email" -> normalised.put(field, value.toLowerCase(Locale.ROOT));
                default -> normalised.put(field, value);
            }
        });
        return normalised;
    }

    private String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").trim();
    }

    /** Keeps the last 10 to 15 digits and drops a country code or a leading zero. */
    String normalisePhone(String value) {
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            return digits.substring(2);
        }
        if (digits.length() == 11 && digits.startsWith("0")) {
            return digits.substring(1);
        }
        return digits;
    }

    /** Accepts the common date spellings and always returns yyyy-MM-dd. */
    String normaliseDate(String value) {
        String candidate = value.trim();
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                LocalDate date = LocalDate.parse(candidate, format);
                return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException ignored) {
                // try the next spelling
            }
        }
        return candidate;
    }
}
