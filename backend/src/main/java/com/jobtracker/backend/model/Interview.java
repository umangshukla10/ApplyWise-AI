package com.jobtracker.backend.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entity representing an interview round (Technical, Behavioral, HR, System Design)
 * associated with a user and optionally linked to a JobApplication.
 */
@Entity
@Table(name = "interviews", indexes = {
        @Index(name = "idx_interviews_user_id", columnList = "user_id"),
        @Index(name = "idx_interviews_date", columnList = "interview_date"),
        @Index(name = "idx_interviews_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Interview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private JobApplication jobApplication;

    @Column(nullable = false, length = 150)
    private String companyName;

    @Column(nullable = false, length = 150)
    private String jobRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private InterviewType interviewType = InterviewType.TECHNICAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    @Column(name = "interview_date", nullable = false)
    private LocalDateTime interviewDate;

    @Column(length = 255)
    private String location; // Meeting link or physical address

    @Column(name = "interviewer_names", length = 255)
    private String interviewerNames;

    @Column(columnDefinition = "TEXT")
    private String notes; // Prep questions, topics to revise

    @Column(columnDefinition = "TEXT")
    private String feedback; // Post-interview reflections

    @Column
    private Integer rating; // 1 to 5 candidate self-performance rating

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = InterviewStatus.SCHEDULED;
        }
        if (this.interviewType == null) {
            this.interviewType = InterviewType.TECHNICAL;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
