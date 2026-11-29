package com.jobtracker.backend.service;

import com.jobtracker.backend.dto.ResumeResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service managing Resume uploads, validation, Apache PDFBox text extraction,
 * safe storage outside web root, and version lifecycle.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;

    @Value("${app.storage.upload-dir:uploads/resumes}")
    private String uploadDir;

    @Value("${app.storage.max-file-size:10485760}") // Default: 10MB
    private long maxFileSize;

    // PDF Magic Bytes signature: %PDF- (0x25, 0x50, 0x44, 0x46, 0x2D)
    private static final byte[] PDF_MAGIC_BYTES = "%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    private User getCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new UnauthorizedException("User is not authenticated");
        }
        String email = auth.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    /**
     * Upload a PDF resume, validate its contents and magic bytes, extract text using Apache PDFBox,
     * save to secure disk storage, and manage versioning.
     */
    @Transactional
    public ResumeResponse uploadResume(MultipartFile file, boolean setActive) {
        User user = getCurrentUser();

        // 1. Validate file presence and size
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file cannot be empty");
        }
        if (file.getSize() > maxFileSize) {
            throw new BadRequestException(String.format("File size exceeds maximum allowed limit of %d MB", maxFileSize / (1024 * 1024)));
        }

        // 2. Validate filename and extension
        String originalFilename = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "resume.pdf"));
        if (originalFilename.contains("..") || originalFilename.contains("/") || originalFilename.contains("\\")) {
            throw new BadRequestException("Filename contains invalid path sequence");
        }
        if (!originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new BadRequestException("Only PDF files (.pdf) are supported");
        }

        // 3. Validate MIME type
        String contentType = file.getContentType();
        if (contentType != null && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/x-pdf")) {
            throw new BadRequestException("Invalid content type. Only application/pdf is supported");
        }

        // 4. Validate PDF Magic Bytes (%PDF-)
        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Failed to read uploaded file: " + e.getMessage());
        }

        if (!hasPdfMagicBytes(fileBytes)) {
            throw new BadRequestException("Invalid PDF file structure. File content signature does not match PDF format");
        }

        // 5. Extract Text via Apache PDFBox
        String extractedText = extractTextFromPdf(fileBytes, originalFilename);

        // 6. Safe Disk Storage (outside web-accessible directories)
        Path storageDirectory = Paths.get(uploadDir, String.valueOf(user.getId())).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageDirectory);
        } catch (IOException e) {
            log.error("Could not create storage directory: {}", storageDirectory, e);
            throw new RuntimeException("Could not create secure storage directory for resumes", e);
        }

        String storedFileName = UUID.randomUUID() + ".pdf";
        Path targetPath = storageDirectory.resolve(storedFileName).normalize();

        // Prevent directory traversal
        if (!targetPath.startsWith(storageDirectory)) {
            throw new BadRequestException("Cannot store file outside current storage directory");
        }

        try {
            Files.write(targetPath, fileBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            log.error("Failed to write resume file to disk: {}", targetPath, e);
            throw new RuntimeException("Failed to store resume file", e);
        }

        // 7. Version Management
        Integer currentMaxVersion = resumeRepository.findMaxVersionByUserId(user.getId());
        int nextVersion = (currentMaxVersion != null ? currentMaxVersion : 0) + 1;

        // If user has no active resume or requested setActive, activate this one and deactivate others
        boolean shouldBeActive = setActive || resumeRepository.countByUserId(user.getId()) == 0;
        if (shouldBeActive) {
            resumeRepository.deactivateAllForUser(user.getId());
        }

        int wordCount = (extractedText != null && !extractedText.isBlank())
                ? extractedText.trim().split("\\s+").length
                : 0;

        Resume resume = Resume.builder()
                .user(user)
                .fileName(originalFilename)
                .storedFileName(storedFileName)
                .fileType("application/pdf")
                .fileSize(file.getSize())
                .storagePath(targetPath.toString())
                .extractedText(extractedText)
                .wordCount(wordCount)
                .version(nextVersion)
                .isActive(shouldBeActive)
                .build();

        Resume saved = resumeRepository.save(resume);
        log.info("User {} uploaded resume '{}' (version {}, active={})",
                user.getEmail(), saved.getFileName(), saved.getVersion(), saved.isActive());

        return ResumeResponse.fromEntity(saved);
    }

    /**
     * Retrieve all resumes for the current authenticated user, ordered by newest version first.
     */
    @Transactional(readOnly = true)
    public List<ResumeResponse> getAllResumes() {
        User user = getCurrentUser();
        return resumeRepository.findByUserIdOrderByVersionDesc(user.getId())
                .stream()
                .map(ResumeResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Retrieve a specific resume by ID for the current authenticated user.
     */
    @Transactional(readOnly = true)
    public ResumeResponse getResumeById(Long id) {
        User user = getCurrentUser();
        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + id));
        return ResumeResponse.fromEntity(resume);
    }

    /**
     * Retrieve the currently active resume for the authenticated user.
     */
    @Transactional(readOnly = true)
    public ResumeResponse getActiveResume() {
        User user = getCurrentUser();
        Resume resume = resumeRepository.findByUserIdAndIsActiveTrue(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No active resume found for this user"));
        return ResumeResponse.fromEntity(resume);
    }

    /**
     * Set a specific resume version as active for the authenticated user.
     */
    @Transactional
    public ResumeResponse activateResume(Long id) {
        User user = getCurrentUser();
        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + id));

        resumeRepository.deactivateAllForUser(user.getId());
        resume.setActive(true);
        Resume updated = resumeRepository.save(resume);

        log.info("User {} activated resume id {} (version {})", user.getEmail(), updated.getId(), updated.getVersion());
        return ResumeResponse.fromEntity(updated);
    }

    /**
     * Delete a resume by ID, including its stored file from disk.
     * Promotes the latest remaining version to active if the deleted resume was active.
     */
    @Transactional
    public void deleteResume(Long id) {
        User user = getCurrentUser();
        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + id));

        boolean wasActive = resume.isActive();
        String storagePath = resume.getStoragePath();

        // 1. Delete entity record from database
        resumeRepository.delete(resume);

        // 2. Delete physical file from disk
        if (storagePath != null) {
            try {
                Files.deleteIfExists(Path.of(storagePath));
                log.info("Deleted physical file from disk: {}", storagePath);
            } catch (IOException e) {
                log.warn("Could not delete physical resume file at {}: {}", storagePath, e.getMessage());
            }
        }

        // 3. If deleted resume was active, promote the newest remaining version to active
        if (wasActive) {
            resumeRepository.findFirstByUserIdOrderByVersionDesc(user.getId())
                    .ifPresent(nextActive -> {
                        nextActive.setActive(true);
                        resumeRepository.save(nextActive);
                        log.info("Promoted resume id {} (version {}) to active following deletion",
                                nextActive.getId(), nextActive.getVersion());
                    });
        }

        log.info("User {} deleted resume id {}", user.getEmail(), id);
    }

    /**
     * Download the original PDF file for a resume belonging to the authenticated user.
     */
    @Transactional(readOnly = true)
    public ResourceAndMetadata downloadResume(Long id) {
        User user = getCurrentUser();
        Resume resume = resumeRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + id));

        Path filePath = Path.of(resume.getStoragePath()).normalize();
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("Resume file not found or is unreadable on server");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            return new ResourceAndMetadata(resource, resume.getFileName(), resume.getFileSize());
        } catch (MalformedURLException e) {
            throw new RuntimeException("Error resolving resume file resource", e);
        }
    }

    /**
     * Inspect the first bytes of a file to check for standard PDF magic header (%PDF-).
     */
    private boolean hasPdfMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
            if (bytes[i] != PDF_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Extract text from PDF bytes using Apache PDFBox.
     */
    private String extractTextFromPdf(byte[] pdfBytes, String filename) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            if (document.isEncrypted()) {
                throw new BadRequestException("Password-protected or encrypted PDF files are not supported");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String rawText = stripper.getText(document);

            if (rawText == null || rawText.isBlank()) {
                log.warn("PDF resume '{}' has no extractable text. May be an image-only scanned document.", filename);
                return "";
            }

            // Clean non-printable ASCII control characters while preserving standard whitespaces
            return rawText.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();
        } catch (BadRequestException e) {
            throw e;
        } catch (IOException e) {
            log.error("Failed to parse PDF document for file: {}", filename, e);
            throw new BadRequestException("Failed to parse PDF document: " + e.getMessage());
        }
    }

    /**
     * Helper record holding the Resource and original filename for downloads.
     */
    public record ResourceAndMetadata(Resource resource, String fileName, Long fileSize) {}
}
