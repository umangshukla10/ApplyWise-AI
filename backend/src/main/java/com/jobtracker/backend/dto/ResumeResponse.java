package com.jobtracker.backend.dto;

import com.jobtracker.backend.model.Resume;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeResponse {

    private Long id;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String formattedFileSize;
    private Integer version;
    private boolean isActive;
    private Integer wordCount;
    private String extractedText;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ResumeResponse fromEntity(Resume resume) {
        if (resume == null) {
            return null;
        }
        return ResumeResponse.builder()
                .id(resume.getId())
                .fileName(resume.getFileName())
                .fileType(resume.getFileType())
                .fileSize(resume.getFileSize())
                .formattedFileSize(formatFileSize(resume.getFileSize()))
                .version(resume.getVersion())
                .isActive(resume.isActive())
                .wordCount(resume.getWordCount() != null ? resume.getWordCount() : 0)
                .extractedText(resume.getExtractedText())
                .createdAt(resume.getCreatedAt())
                .updatedAt(resume.getUpdatedAt())
                .build();
    }

    public static String formatFileSize(Long bytes) {
        if (bytes == null || bytes <= 0) {
            return "0 B";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
