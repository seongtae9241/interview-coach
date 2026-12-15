package com.interviewcoach.domain.practice.domain;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, Long> {

    Optional<InterviewSession> findByIdAndMemberId(Long sessionId, Long memberId);

    List<InterviewSession> findAllByMemberIdOrderByStartedAtDesc(Long memberId, Pageable pageable);

    long countByMemberIdAndStatus(Long memberId, SessionStatus status);
}
