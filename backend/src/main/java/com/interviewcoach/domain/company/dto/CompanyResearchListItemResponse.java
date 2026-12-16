package com.interviewcoach.domain.company.dto;

import com.interviewcoach.domain.company.domain.CompanyResearch;
import com.interviewcoach.domain.company.domain.CompanyResearchStatus;

import java.time.LocalDateTime;

/** 지난 회사 분석 목록의 한 줄 */
public record CompanyResearchListItemResponse(Long researchId, String companyName, String positionName,
                                              CompanyResearchStatus status, LocalDateTime createdAt) {

    public static CompanyResearchListItemResponse from(CompanyResearch research) {
        return new CompanyResearchListItemResponse(research.getId(), research.getCompanyName(), research.getPositionName(),
                research.getStatus(), research.getCreatedAt());
    }
}
