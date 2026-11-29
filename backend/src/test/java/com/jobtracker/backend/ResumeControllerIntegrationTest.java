package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.SavedQuestionRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.security.JwtService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResumeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private SavedQuestionRepository savedQuestionRepository;

    @Autowired
    private com.jobtracker.backend.repository.InterviewRepository interviewRepository;

    @Autowired
    private JwtService jwtService;

    private String userToken;
    private String otherUserToken;
    private User testUser;
    private User otherUser;
    private byte[] samplePdfBytes;

    @BeforeEach
    void setUp() throws IOException {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();

        testUser = userRepository.save(User.builder()
                .name("Alice")
                .email("alice@applywise.ai")
                .password("$2a$10$abcdefghijklmnopqrstuvwxyzABCDEF")
                .build());

        otherUser = userRepository.save(User.builder()
                .name("Bob")
                .email("bob@applywise.ai")
                .password("$2a$10$abcdefghijklmnopqrstuvwxyzABCDEF")
                .build());

        userToken = jwtService.generateToken(testUser.getEmail());
        otherUserToken = jwtService.generateToken(otherUser.getEmail());

        samplePdfBytes = createTestPdf("Alice Morgan - Senior Java Engineer with Spring Cloud and Docker");
    }

    private static byte[] createTestPdf(String text) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(100, 700);
                cs.showText(text);
                cs.endText();
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        }
    }

    @Test
    @DisplayName("Upload PDF successfully via POST /api/resumes/upload")
    void testUploadResumeSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "Alice_Morgan_Resume.pdf",
                "application/pdf",
                samplePdfBytes
        );

        mockMvc.perform(multipart("/api/resumes/upload")
                        .file(file)
                        .param("setActive", "true")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.fileName", is("Alice_Morgan_Resume.pdf")))
                .andExpect(jsonPath("$.data.version", is(1)))
                .andExpect(jsonPath("$.data.active", is(true)))
                .andExpect(jsonPath("$.data.extractedText", containsString("Alice Morgan - Senior Java Engineer")));
    }

    @Test
    @DisplayName("Upload invalid file type returns 400 Bad Request")
    void testUploadInvalidFileTypeFails() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malicious.sh",
                "text/x-shellscript",
                "echo 'hello'".getBytes()
        );

        mockMvc.perform(multipart("/api/resumes/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("Get all resumes returns user's versions via GET /api/resumes")
    void testGetAllResumes() throws Exception {
        // Create 2 resumes for Alice
        Resume r1 = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("resume_v1.pdf")
                .storedFileName("uuid1.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid1.pdf")
                .version(1)
                .isActive(false)
                .extractedText("Text version 1")
                .build());

        Resume r2 = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("resume_v2.pdf")
                .storedFileName("uuid2.pdf")
                .fileType("application/pdf")
                .fileSize(1200L)
                .storagePath("/tmp/uuid2.pdf")
                .version(2)
                .isActive(true)
                .extractedText("Text version 2")
                .build());

        mockMvc.perform(get("/api/resumes")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].version", is(2)))
                .andExpect(jsonPath("$.data[1].version", is(1)));
    }

    @Test
    @DisplayName("Get active resume returns active version via GET /api/resumes/active")
    void testGetActiveResume() throws Exception {
        resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("active.pdf")
                .storedFileName("uuid-act.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid-act.pdf")
                .version(1)
                .isActive(true)
                .extractedText("Active content")
                .build());

        mockMvc.perform(get("/api/resumes/active")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.fileName", is("active.pdf")))
                .andExpect(jsonPath("$.data.active", is(true)));
    }

    @Test
    @DisplayName("Activate resume switches active version via PATCH /api/resumes/{id}/activate")
    void testActivateResume() throws Exception {
        Resume r1 = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("r1.pdf")
                .storedFileName("u1.pdf")
                .fileType("application/pdf")
                .fileSize(500L)
                .storagePath("/tmp/u1.pdf")
                .version(1)
                .isActive(true)
                .build());

        Resume r2 = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("r2.pdf")
                .storedFileName("u2.pdf")
                .fileType("application/pdf")
                .fileSize(600L)
                .storagePath("/tmp/u2.pdf")
                .version(2)
                .isActive(false)
                .build());

        mockMvc.perform(patch("/api/resumes/" + r2.getId() + "/activate")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.id", is(r2.getId().intValue())))
                .andExpect(jsonPath("$.data.active", is(true)));
    }

    @Test
    @DisplayName("Download resume streams PDF via GET /api/resumes/{id}/download")
    void testDownloadResume() throws Exception {
        Path tempFile = Files.createTempFile("test-download", ".pdf");
        Files.write(tempFile, samplePdfBytes);

        Resume resume = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("Alice_Download.pdf")
                .storedFileName(tempFile.getFileName().toString())
                .fileType("application/pdf")
                .fileSize((long) samplePdfBytes.length)
                .storagePath(tempFile.toAbsolutePath().toString())
                .version(1)
                .isActive(true)
                .build());

        mockMvc.perform(get("/api/resumes/" + resume.getId() + "/download")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", containsString("Alice_Download.pdf")))
                .andExpect(content().bytes(samplePdfBytes));

        Files.deleteIfExists(tempFile);
    }

    @Test
    @DisplayName("Delete resume removes record via DELETE /api/resumes/{id}")
    void testDeleteResume() throws Exception {
        Path tempFile = Files.createTempFile("test-del", ".pdf");
        Files.write(tempFile, samplePdfBytes);

        Resume resume = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("Alice_Delete.pdf")
                .storedFileName(tempFile.getFileName().toString())
                .fileType("application/pdf")
                .fileSize((long) samplePdfBytes.length)
                .storagePath(tempFile.toAbsolutePath().toString())
                .version(1)
                .isActive(true)
                .build());

        mockMvc.perform(delete("/api/resumes/" + resume.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // Verify entity is removed
        mockMvc.perform(get("/api/resumes/" + resume.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Tenant isolation: Bob cannot view or delete Alice's resume")
    void testTenantIsolation() throws Exception {
        Resume aliceResume = resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("alice_private.pdf")
                .storedFileName("priv.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/priv.pdf")
                .version(1)
                .isActive(true)
                .build());

        // Bob attempts to get Alice's resume
        mockMvc.perform(get("/api/resumes/" + aliceResume.getId())
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());

        // Bob attempts to delete Alice's resume
        mockMvc.perform(delete("/api/resumes/" + aliceResume.getId())
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Unauthenticated request returns 401 Unauthorized")
    void testUnauthenticatedAccessFails() throws Exception {
        mockMvc.perform(get("/api/resumes"))
                .andExpect(status().isUnauthorized());
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
    }
}
