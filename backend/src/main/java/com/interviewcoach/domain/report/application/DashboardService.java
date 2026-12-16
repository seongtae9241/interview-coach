package com.interviewcoach.domain.report.application;

import com.interviewcoach.domain.feedback.application.AiFeedbackService;
import com.interviewcoach.domain.feedback.dto.AiStatusResponse;
import com.interviewcoach.domain.member.application.AuthService;
import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.domain.InterviewSessionRepository;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
import com.interviewcoach.domain.practice.domain.SessionStatus;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.domain.report.dto.DashboardResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** 첫 화면에 필요한 숫자들을 가벼운 count 쿼리로만 모은다 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final AuthService authService;
    private final QuestionRepository questionRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final InterviewSessionRepository interviewSessionRepository;
    private final AiFeedbackService aiFeedbackService;
    private final Clock applicationClock;

    public DashboardResponse buildDashboard(Long memberId) {
        AiStatusResponse aiStatus = aiFeedbackService.getStatus(memberId);
        return new DashboardResponse(
                authService.findMember(memberId).nickname(),
                (int) questionRepository.count(),
                (int) questionProgressRepository.countByMemberId(memberId),
                (int) questionProgressRepository.countByMemberIdAndCurrentMode(memberId, AnswerMode.SUBJECTIVE),
                questionProgressRepository.countByMemberIdAndNextReviewAtLessThanEqual(memberId, LocalDateTime.now(applicationClock)),
                answerRecordRepository.countByMemberId(memberId),
                interviewSessionRepository.countByMemberIdAndStatus(memberId, SessionStatus.IN_PROGRESS),
                aiStatus.available(),
                aiStatus.budget().remainingUsd());
    }
}
