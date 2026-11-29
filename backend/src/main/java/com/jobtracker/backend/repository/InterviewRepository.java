package com.jobtracker.backend.repository;

import com.jobtracker.backend.model.Interview;
import com.jobtracker.backend.model.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByUserIdOrderByInterviewDateAsc(Long userId);

    List<Interview> findByUserIdAndStatusOrderByInterviewDateAsc(Long userId, InterviewStatus status);

    List<Interview> findByUserIdAndInterviewDateAfterOrderByInterviewDateAsc(Long userId, LocalDateTime date);

    List<Interview> findByUserIdAndInterviewDateBeforeOrderByInterviewDateDesc(Long userId, LocalDateTime date);

    Optional<Interview> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, InterviewStatus status);

    @Query("SELECT COUNT(i) FROM Interview i WHERE i.user.id = :userId AND i.interviewDate >= :now AND i.status = 'SCHEDULED'")
    long countUpcomingInterviews(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    List<Interview> findByJobApplicationIdOrderByInterviewDateAsc(Long applicationId);
}
