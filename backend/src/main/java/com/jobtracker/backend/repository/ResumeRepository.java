package com.jobtracker.backend.repository;

import com.jobtracker.backend.model.Resume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByUserIdOrderByVersionDesc(Long userId);

    Optional<Resume> findByIdAndUserId(Long id, Long userId);

    Optional<Resume> findByUserIdAndIsActiveTrue(Long userId);

    Optional<Resume> findFirstByUserIdOrderByVersionDesc(Long userId);

    long countByUserId(Long userId);

    @Query("SELECT COALESCE(MAX(r.version), 0) FROM Resume r WHERE r.user.id = :userId")
    Integer findMaxVersionByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("UPDATE Resume r SET r.isActive = false WHERE r.user.id = :userId AND r.isActive = true")
    void deactivateAllForUser(@Param("userId") Long userId);
}
