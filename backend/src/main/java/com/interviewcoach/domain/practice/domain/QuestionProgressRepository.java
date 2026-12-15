package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.QuestionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionProgressRepository extends JpaRepository<QuestionProgress, Long> {

    Optional<QuestionProgress> findByMemberIdAndQuestionId(Long memberId, Long questionId);

    @Query("select progress from QuestionProgress progress join fetch progress.question question "
            + "where progress.memberId = :memberId and question.category in :categories")
    List<QuestionProgress> findAllWithQuestion(@Param("memberId") Long memberId, @Param("categories") Collection<QuestionCategory> categories);

    @Query("select progress from QuestionProgress progress join fetch progress.question where progress.memberId = :memberId")
    List<QuestionProgress> findAllWithQuestionByMemberId(@Param("memberId") Long memberId);

    long countByMemberIdAndNextReviewAtLessThanEqual(Long memberId, LocalDateTime now);

    long countByMemberIdAndCurrentMode(Long memberId, AnswerMode currentMode);

    long countByMemberId(Long memberId);
}
