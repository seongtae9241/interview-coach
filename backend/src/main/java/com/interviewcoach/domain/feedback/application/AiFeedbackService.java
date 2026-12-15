package com.interviewcoach.domain.feedback.application;

import com.interviewcoach.domain.feedback.domain.AiFeedbackRepository;
import com.interviewcoach.domain.feedback.dto.AiFeedbackResponse;
import com.interviewcoach.domain.feedback.dto.AiStatusResponse;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewClient;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewUnavailableException;
import com.interviewcoach.domain.feedback.infrastructure.AnswerReviewInput;
import com.interviewcoach.domain.feedback.infrastructure.AnswerReviewOutput;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 주관식 답변 AI 첨삭.
 * 흐름: 이미 첨삭했으면 저장본 반환 → 내 주관식 답변인지 확인 → 하루 한도 확인 → (트랜잭션 밖) Claude 호출 → 저장·복습 일정 보정
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiFeedbackService {

    private final AiFeedbackRepository aiFeedbackRepository;
    private final AiFeedbackTransactions aiFeedbackTransactions;
    private final AiUsagePolicy aiUsagePolicy;
    private final AiProperties aiProperties;
    private final Optional<AiReviewClient> aiReviewClient;

    @Transactional(readOnly = true)
    public AiStatusResponse getStatus(Long memberId) {
        return new AiStatusResponse(aiReviewClient.isPresent(), aiUsagePolicy.remainingToday(memberId), aiProperties.dailyLimitPerMember());
    }

    @Transactional(readOnly = true)
    public Optional<AiFeedbackResponse> findFeedback(Long memberId, Long answerRecordId) {
        return aiFeedbackRepository.findByAnswerRecordIdAndMemberId(answerRecordId, memberId).map(AiFeedbackResponse::from);
    }

    /** 이 메서드에는 트랜잭션을 걸지 않는다: AI 응답을 기다리는 수십 초 동안 DB 커넥션을 붙잡지 않기 위해 */
    public AiFeedbackResponse requestFeedback(Long memberId, Long answerRecordId) {
        Optional<AiFeedbackResponse> existingFeedback = findFeedback(memberId, answerRecordId);
        if (existingFeedback.isPresent()) {
            return existingFeedback.get();
        }
        AiReviewClient availableClient = aiReviewClient.orElseThrow(() -> new BusinessException(ErrorCode.AI_TEMPORARILY_UNAVAILABLE));
        AnswerReviewInput reviewInput = aiFeedbackTransactions.loadReviewInput(memberId, answerRecordId);
        aiUsagePolicy.checkDailyLimit(memberId);

        AnswerReviewOutput reviewOutput;
        try {
            reviewOutput = availableClient.reviewAnswer(reviewInput);
        } catch (AiReviewUnavailableException aiUnavailable) {
            log.warn("AI 첨삭 실패 answerRecordId={}: {}", answerRecordId, aiUnavailable.getMessage());
            throw new BusinessException(ErrorCode.AI_TEMPORARILY_UNAVAILABLE);
        }
        return aiFeedbackTransactions.saveFeedback(memberId, answerRecordId, reviewOutput, availableClient.modelName());
    }
}
