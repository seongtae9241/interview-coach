package com.interviewcoach.domain.executive.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ExecutiveInterviewRepository extends JpaRepository<ExecutiveInterview, Long> {

    List<ExecutiveInterview> findTop30ByMemberIdOrderByCreatedAtDesc(Long memberId);

    List<ExecutiveInterview> findTop3ByMemberIdAndStatusOrderByFinishedAtDesc(Long memberId, ExecutiveInterviewStatus status);

    long countByMemberIdAndCreatedAtGreaterThanEqual(Long memberId, LocalDateTime from);

    /** 잠금(busyUntil)을 걸고 풀 때 동시 요청을 줄 세운다 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from ExecutiveInterview i where i.id = :interviewId")
    Optional<ExecutiveInterview> findByIdForUpdate(@Param("interviewId") Long interviewId);
}
