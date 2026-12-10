package com.sumanth.docverify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End to end over the real HTTP layer, in mock mode, with an in-memory database. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:docverify-test;DB_CLOSE_DELAY=-1",
        "docverify.llm.provider=mock"
})
@AutoConfigureMockMvc
class VerificationApiTest {

    private static final String DOCUMENT = """
            Full Name: Sumanth Varap
            Email: sumanthvarap18@gmail.com
            Phone: 9876543210
            Document No: AB-1234567
            Date of Birth: 19/05/2002
            Valid Until: 31/12/2030
            Address: 12 MG Road, Hyderabad, Telangana 500001
            """;

    @Autowired
    private MockMvc mockMvc;

    private MockMultipartFile document() {
        return new MockMultipartFile("file", "id-card.txt", "text/plain",
                DOCUMENT.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void verifiesAnUploadedDocument() throws Exception {
        mockMvc.perform(multipart("/api/documents").file(document()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overallStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.provider").value("mock"))
                .andExpect(jsonPath("$.fields", hasSize(7)))
                .andExpect(jsonPath("$.fields[0].field").value("fullName"))
                .andExpect(jsonPath("$.fields[0].status").value("VERIFIED"));
    }

    @Test
    void flagsADocumentThatDisagreesWithTheExpectedRecord() throws Exception {
        mockMvc.perform(multipart("/api/documents")
                        .file(document())
                        .param("record", "{\"email\":\"someone.else@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overallStatus").value("NEEDS_REVIEW"))
                .andExpect(jsonPath("$.fields[1].field").value("email"))
                .andExpect(jsonPath("$.fields[1].status").value("MISMATCH"));
    }

    @Test
    void rejectsAnUnsupportedFileType() throws Exception {
        MockMultipartFile image = new MockMultipartFile("file", "scan.png", "image/png",
                "not really a png".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/documents").file(image))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void rejectsABadExpectedRecord() throws Exception {
        mockMvc.perform(multipart("/api/documents")
                        .file(document())
                        .param("record", "not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listsHistoryAndReturnsNotFoundForAnUnknownId() throws Exception {
        mockMvc.perform(multipart("/api/documents").file(document()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value("id-card.txt"));

        mockMvc.perform(get("/api/documents/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void reportsTheLiveProvider() throws Exception {
        mockMvc.perform(get("/api/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("mock"));
    }

    @Test
    void exposesTheRules() throws Exception {
        mockMvc.perform(get("/api/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)));
    }
}
