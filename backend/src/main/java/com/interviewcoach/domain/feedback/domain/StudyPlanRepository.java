package com.interviewcoach.domain.feedback.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface StudyPlanRepository extends JpaRepository<StudyPlan, Long> {

    Optional<StudyPlan> findFirstByMemberIdOrderByCreatedAtDesc(Long memberId);

    long countByMemberIdAndCreatedAtGreaterThanEqual(Long memberId, LocalDateTime startOfDay);
}
