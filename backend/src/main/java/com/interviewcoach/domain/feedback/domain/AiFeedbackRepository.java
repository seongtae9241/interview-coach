package com.interviewcoach.domain.feedback.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AiFeedbackRepository extends JpaRepository<AiFeedback, Long> {

    Optional<AiFeedback> findByAnswerRecordIdAndMemberId(Long answerRecordId, Long memberId);

    boolean existsByAnswerRecordId(Long answerRecordId);

    long countByMemberIdAndCreatedAtGreaterThanEqual(Long memberId, LocalDateTime startOfDay);

    List<AiFeedback> findAllByMemberId(Long memberId);
}
