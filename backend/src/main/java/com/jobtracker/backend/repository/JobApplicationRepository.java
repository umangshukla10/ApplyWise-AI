package com.jobtracker.backend.repository;

import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByUserId(Long userId);

    Page<JobApplication> findByUserId(Long userId, Pageable pageable);

    Optional<JobApplication> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, ApplicationStatus status);

    @Query("SELECT a FROM JobApplication a WHERE a.user.id = :userId " +
           "AND (:status IS NULL OR a.status = :status) " +
           "AND (:jobType IS NULL OR a.jobType = :jobType) " +
           "AND (:search IS NULL OR :search = '' " +
           "     OR LOWER(a.companyName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "     OR LOWER(a.jobRole) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<JobApplication> searchAndFilter(
            @Param("userId") Long userId,
            @Param("status") ApplicationStatus status,
            @Param("jobType") JobType jobType,
            @Param("search") String search,
            Pageable pageable
    );
}
