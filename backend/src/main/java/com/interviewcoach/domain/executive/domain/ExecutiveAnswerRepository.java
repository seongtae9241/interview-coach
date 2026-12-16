package com.interviewcoach.domain.executive.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ExecutiveAnswerRepository extends JpaRepository<ExecutiveAnswer, Long> {

    List<ExecutiveAnswer> findByTurnIdInOrderByTurnIdAscAttemptNoAsc(Collection<Long> turnIds);

    List<ExecutiveAnswer> findByTurnIdOrderByAttemptNoAsc(Long turnId);
}
