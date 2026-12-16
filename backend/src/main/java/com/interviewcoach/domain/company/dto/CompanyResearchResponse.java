package com.interviewcoach.domain.company.dto;

import com.interviewcoach.domain.company.domain.CompanyResearchStatus;
import com.interviewcoach.domain.company.infrastructure.CompanyResearchOutput;
import com.interviewcoach.domain.company.infrastructure.ResearchSource;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 회사 분석 1건. 조사 중(PENDING)이면 result 가 비어 있고, 화면은 몇 초마다 다시 조회한다.
 *
 * @param recommendedCategories 추천 분야를 질문 은행 분야와 연결한 목록 (바로 모의 면접을 시작할 때 쓴다)
 * @param sources               조사에 쓰인 웹 문서 (API 응답에서 꺼낸 실제 주소)
 * @param progress              조사 중일 때만: 지금 어느 단계에서 무엇을 하고 있는지 (끝났거나 알 수 없으면 null)
 */
public record CompanyResearchResponse(
        Long researchId,
        String companyName,
        String positionName,
        CompanyResearchStatus status,
        String failureReason,
        CompanyResearchOutput result,
        List<RecommendedCategory> recommendedCategories,
        List<ResearchSource> sources,
        String modelName,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        CompanyResearchProgress progress
) {
    public record RecommendedCategory(String category, String displayName, int priority, String reason,
                                      List<String> focusTopics, long questionCount) {
    }
}
