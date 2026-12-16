package com.interviewcoach.domain.executive.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExecutiveTurnRepository extends JpaRepository<ExecutiveTurn, Long> {

    List<ExecutiveTurn> findByInterviewIdOrderBySequenceNoAsc(Long interviewId);
}
