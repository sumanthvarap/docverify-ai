package com.sumanth.docverify.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumanth.docverify.llm.LlmClient;
import com.sumanth.docverify.rules.FieldRules;
import com.sumanth.docverify.service.DocumentVerificationService;
import com.sumanth.docverify.service.VerificationOutcome;
import com.sumanth.docverify.web.dto.RuleView;
import com.sumanth.docverify.web.dto.VerificationResponse;
import com.sumanth.docverify.web.dto.VerificationSummary;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class DocumentController {

    private final DocumentVerificationService service;
    private final ObjectMapper objectMapper;
    private final LlmClient llmClient;

    public DocumentController(DocumentVerificationService service, ObjectMapper objectMapper, LlmClient llmClient) {
        this.service = service;
        this.objectMapper = objectMapper;
        this.llmClient = llmClient;
    }

    /**
     * Upload a document and get the per-field verdicts back.
     *
     * @param file   the document: .txt, .csv, .md or .pdf
     * @param record optional JSON object of the values the record is expected to hold
     */
    @PostMapping(path = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VerificationResponse> verify(@RequestPart("file") MultipartFile file,
                                                       @RequestParam(value = "record", required = false) String record)
            throws IOException {
        Map<String, String> expected = parseExpectedRecord(record);
        VerificationOutcome outcome = service.verify(
                file.getBytes(), file.getOriginalFilename(), file.getContentType(), expected);
        return ResponseEntity
                .created(URI.create("/api/documents/" + outcome.id()))
                .body(VerificationResponse.from(outcome));
    }

    @GetMapping("/documents")
    public List<VerificationSummary> history() {
        return service.history().stream().map(VerificationSummary::from).toList();
    }

    @GetMapping("/documents/{id}")
    public VerificationResponse byId(@PathVariable UUID id) {
        return VerificationResponse.from(service.find(id));
    }

    /** Which provider is live, so the page can say so instead of guessing. */
    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("provider", llmClient.providerName(), "rules", FieldRules.all().size());
    }

    @GetMapping("/rules")
    public List<RuleView> rules() {
        return FieldRules.all().stream().map(RuleView::from).toList();
    }

    private Map<String, String> parseExpectedRecord(String record) {
        if (record == null || record.isBlank()) {
            return Map.of();
        }
        JsonNode node;
        try {
            node = objectMapper.readTree(record);
        } catch (Exception e) {
            throw new IllegalArgumentException("record must be a JSON object, for example {\"email\":\"name@example.com\"}.");
        }
        if (!node.isObject()) {
            throw new IllegalArgumentException("record must be a JSON object, for example {\"email\":\"name@example.com\"}.");
        }
        Map<String, String> expected = new LinkedHashMap<>();
        node.properties().forEach(entry -> {
            JsonNode value = entry.getValue();
            if (value != null && !value.isNull()) {
                expected.put(entry.getKey(), value.asText());
            }
        });
        return expected;
    }
}
