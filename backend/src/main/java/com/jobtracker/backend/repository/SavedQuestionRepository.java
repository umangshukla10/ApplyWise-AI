package com.jobtracker.backend.repository;

import com.jobtracker.backend.model.QuestionCategory;
import com.jobtracker.backend.model.SavedQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SavedQuestionRepository extends JpaRepository<SavedQuestion, Long> {

    List<SavedQuestion> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<SavedQuestion> findByUserIdAndCategoryOrderByCreatedAtDesc(Long userId, QuestionCategory category);

    List<SavedQuestion> findByUserIdAndIsBookmarkedTrueOrderByCreatedAtDesc(Long userId);

    List<SavedQuestion> findByUserIdAndIsMasteredOrderByCreatedAtDesc(Long userId, boolean isMastered);

    List<SavedQuestion> findByUserIdAndJobApplicationId(Long userId, Long jobApplicationId);

    Optional<SavedQuestion> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndIsMasteredTrue(Long userId);
}
