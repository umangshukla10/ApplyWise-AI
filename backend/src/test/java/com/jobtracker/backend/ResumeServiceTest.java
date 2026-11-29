package com.jobtracker.backend;

import com.jobtracker.backend.dto.ResumeResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.service.ResumeService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ResumeService resumeService;

    @TempDir
    Path tempUploadDir;

    private User currentUser;
    private byte[] validPdfBytes;

    @BeforeEach
    void setUp() throws IOException {
        currentUser = User.builder()
                .id(1L)
                .name("Alex Morgan")
                .email("alex@applywise.ai")
                .password("encoded_pass")
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(currentUser.getEmail(), null, List.of())
        );

        ReflectionTestUtils.setField(resumeService, "uploadDir", tempUploadDir.toString());
        ReflectionTestUtils.setField(resumeService, "maxFileSize", 10485760L); // 10MB

        validPdfBytes = createSamplePdf("Java Backend Developer with Spring Boot and Microservices experience.");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static byte[] createSamplePdf(String content) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(content);
                cs.endText();
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);
            return baos.toByteArray();
        }
    }

    @Test
    @DisplayName("Upload valid PDF extracts text, assigns version and persists")
    void testUploadValidPdfSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(resumeRepository.findMaxVersionByUserId(currentUser.getId())).thenReturn(0);

        when(resumeRepository.save(any(Resume.class))).thenAnswer(invocation -> {
            Resume r = invocation.getArgument(0);
            r.setId(10L);
            r.setCreatedAt(LocalDateTime.now());
            r.setUpdatedAt(LocalDateTime.now());
            return r;
        });

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "software_engineer_resume.pdf",
                "application/pdf",
                validPdfBytes
        );

        ResumeResponse response = resumeService.uploadResume(file, true);

        assertNotNull(response);
        assertEquals(10L, response.getId());
        assertEquals("software_engineer_resume.pdf", response.getFileName());
        assertEquals(1, response.getVersion());
        assertTrue(response.isActive());
        assertTrue(response.getExtractedText().contains("Java Backend Developer"));
        assertTrue(response.getWordCount() > 0);

        verify(resumeRepository).deactivateAllForUser(currentUser.getId());
        verify(resumeRepository).save(any(Resume.class));
    }

    @Test
    @DisplayName("Upload empty file throws BadRequestException")
    void testUploadEmptyFileThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        MockMultipartFile emptyFile = new MockMultipartFile("file", "resume.pdf", "application/pdf", new byte[0]);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                resumeService.uploadResume(emptyFile, true)
        );
        assertTrue(ex.getMessage().contains("empty"));
    }

    @Test
    @DisplayName("Upload non-PDF file extension throws BadRequestException")
    void testUploadNonPdfExtensionThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        MockMultipartFile file = new MockMultipartFile("file", "resume.docx", "application/pdf", validPdfBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                resumeService.uploadResume(file, true)
        );
        assertTrue(ex.getMessage().contains("Only PDF files"));
    }

    @Test
    @DisplayName("Upload invalid MIME type throws BadRequestException")
    void testUploadInvalidMimeTypeThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "image/png", validPdfBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                resumeService.uploadResume(file, true)
        );
        assertTrue(ex.getMessage().contains("content type"));
    }

    @Test
    @DisplayName("Upload file with invalid magic bytes throws BadRequestException")
    void testUploadInvalidMagicBytesThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        byte[] fakeBytes = "NOT_A_REAL_PDF_FILE".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", fakeBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                resumeService.uploadResume(file, true)
        );
        assertTrue(ex.getMessage().contains("signature does not match"));
    }

    @Test
    @DisplayName("Upload oversized file throws BadRequestException")
    void testUploadOversizedFileThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        byte[] oversizedBytes = new byte[11 * 1024 * 1024]; // 11MB (exceeds 10MB limit)
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", oversizedBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                resumeService.uploadResume(file, true)
        );
        assertTrue(ex.getMessage().contains("maximum allowed limit"));
    }

    @Test
    @DisplayName("Retrieve all resumes returns list ordered by version descending")
    void testGetAllResumes() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume r1 = Resume.builder()
                .id(1L)
                .user(currentUser)
                .fileName("resume_v1.pdf")
                .storedFileName("uuid1.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("/tmp/uuid1.pdf")
                .version(1)
                .isActive(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Resume r2 = Resume.builder()
                .id(2L)
                .user(currentUser)
                .fileName("resume_v2.pdf")
                .storedFileName("uuid2.pdf")
                .fileType("application/pdf")
                .fileSize(2048L)
                .storagePath("/tmp/uuid2.pdf")
                .version(2)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(resumeRepository.findByUserIdOrderByVersionDesc(currentUser.getId())).thenReturn(List.of(r2, r1));

        List<ResumeResponse> list = resumeService.getAllResumes();
        assertEquals(2, list.size());
        assertEquals(2, list.get(0).getVersion());
        assertEquals(1, list.get(1).getVersion());
    }

    @Test
    @DisplayName("Get resume by ID returns details when found")
    void testGetResumeByIdSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume resume = Resume.builder()
                .id(5L)
                .user(currentUser)
                .fileName("my_resume.pdf")
                .storedFileName("uuid.pdf")
                .fileType("application/pdf")
                .fileSize(1500L)
                .storagePath("/tmp/uuid.pdf")
                .extractedText("Sample extracted content")
                .version(1)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(resumeRepository.findByIdAndUserId(5L, currentUser.getId())).thenReturn(Optional.of(resume));

        ResumeResponse res = resumeService.getResumeById(5L);
        assertNotNull(res);
        assertEquals(5L, res.getId());
        assertEquals("my_resume.pdf", res.getFileName());
    }

    @Test
    @DisplayName("Get resume by ID throws ResourceNotFoundException when not found")
    void testGetResumeByIdNotFound() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(resumeRepository.findByIdAndUserId(999L, currentUser.getId())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> resumeService.getResumeById(999L));
    }

    @Test
    @DisplayName("Activate resume marks resume active and deactivates others")
    void testActivateResumeSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume resume = Resume.builder()
                .id(7L)
                .user(currentUser)
                .fileName("resume_v1.pdf")
                .storedFileName("uuid.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid.pdf")
                .version(1)
                .isActive(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(resumeRepository.findByIdAndUserId(7L, currentUser.getId())).thenReturn(Optional.of(resume));
        when(resumeRepository.save(any(Resume.class))).thenAnswer(i -> i.getArgument(0));

        ResumeResponse activated = resumeService.activateResume(7L);
        assertTrue(activated.isActive());

        verify(resumeRepository).deactivateAllForUser(currentUser.getId());
        verify(resumeRepository).save(resume);
    }

    @Test
    @DisplayName("Delete resume removes record, deletes file, and promotes remaining version")
    void testDeleteResumeSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume activeToDelete = Resume.builder()
                .id(8L)
                .user(currentUser)
                .fileName("active_resume.pdf")
                .storedFileName("uuid8.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath(tempUploadDir.resolve("uuid8.pdf").toString())
                .version(2)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Resume remainingResume = Resume.builder()
                .id(6L)
                .user(currentUser)
                .fileName("older_resume.pdf")
                .storedFileName("uuid6.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath(tempUploadDir.resolve("uuid6.pdf").toString())
                .version(1)
                .isActive(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(resumeRepository.findByIdAndUserId(8L, currentUser.getId())).thenReturn(Optional.of(activeToDelete));
        when(resumeRepository.findFirstByUserIdOrderByVersionDesc(currentUser.getId())).thenReturn(Optional.of(remainingResume));

        resumeService.deleteResume(8L);

        verify(resumeRepository).delete(activeToDelete);
        assertTrue(remainingResume.isActive());
        verify(resumeRepository).save(remainingResume);
    }
}
