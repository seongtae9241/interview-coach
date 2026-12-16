package com.interviewcoach.domain.company.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CompanyResearchRepository extends JpaRepository<CompanyResearch, Long> {

    List<CompanyResearch> findTop20ByMemberIdOrderByCreatedAtDesc(Long memberId);

    long countByMemberIdAndCreatedAtGreaterThanEqual(Long memberId, LocalDateTime from);

    boolean existsByMemberIdAndStatusAndCreatedAtAfter(Long memberId, CompanyResearchStatus status, LocalDateTime createdAfter);
}
