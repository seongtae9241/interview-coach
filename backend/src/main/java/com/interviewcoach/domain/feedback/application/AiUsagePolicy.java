package com.interviewcoach.domain.feedback.application;

import com.interviewcoach.domain.company.domain.CompanyResearchRepository;
import com.interviewcoach.domain.feedback.domain.AiFeedbackRepository;
import com.interviewcoach.domain.feedback.domain.StudyPlanRepository;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 회원당 하루 AI 호출 횟수를 제한한다 (첨삭 + 학습 계획 + 회사 분석 합산).
 * 키가 유출되지 않더라도, 로그인한 누군가가 버튼을 반복해서 누르면 비용이 샐 수 있으므로 서버에서 막는다.
 */
@Component
@RequiredArgsConstructor
public class AiUsagePolicy {

    private final AiFeedbackRepository aiFeedbackRepository;
    private final StudyPlanRepository studyPlanRepository;
    private final CompanyResearchRepository companyResearchRepository;
    private final AiProperties aiProperties;
    private final Clock applicationClock;

    public void checkDailyLimit(Long memberId) {
        if (countTodayUsage(memberId) >= aiProperties.dailyLimitPerMember()) {
            throw new BusinessException(ErrorCode.AI_DAILY_LIMIT_EXCEEDED);
        }
    }

    public int remainingToday(Long memberId) {
        return (int) Math.max(0, aiProperties.dailyLimitPerMember() - countTodayUsage(memberId));
    }

    private long countTodayUsage(Long memberId) {
        LocalDateTime startOfToday = LocalDate.now(applicationClock).atStartOfDay();
        return aiFeedbackRepository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, startOfToday)
                + studyPlanRepository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, startOfToday)
                + companyResearchRepository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, startOfToday);
    }
}
