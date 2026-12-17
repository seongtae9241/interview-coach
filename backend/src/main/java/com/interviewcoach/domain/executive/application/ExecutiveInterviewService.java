package com.interviewcoach.domain.executive.application;

import com.interviewcoach.domain.aiusage.application.AiBudgetService;
import com.interviewcoach.domain.aiusage.domain.AiFeature;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.executive.dto.ExecutiveAnswerRequest;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewListItemResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewResponse;
import com.interviewcoach.domain.executive.dto.StartExecutiveInterviewRequest;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExampleCheckOutput;
import com.interviewcoach.domain.executive.infrastructure.ExecutiveInterviewClient;
import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewUnavailableException;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.privacy.PersonalInfoMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 임원 면접 시뮬레이션.
 *
 * <p>흐름
 * <ol>
 *   <li>start: 설정 저장 + 첫 질문(자기소개). AI 를 부르지 않는다</li>
 *   <li>answer: 답변 → AI 평가(점수·역량 점수·좋은 점·고칠 점·의심 포인트·개선 예시) + 다음 질문 제안.
 *       즉시 피드백 모드면 같은 질문에 최대 3번까지 다시 답하고 이전 답변과 비교 평가를 받는다</li>
 *   <li>next: 마지막 답변의 제안을 서버 규칙(꼬리 질문 수, 본 질문 수)으로 걸러 다음 질문을 만든다. AI 를 부르지 않는다</li>
 *   <li>finish: 서버가 역량 가중치로 실전/연습 후 점수를 계산하고, AI 가 12개 항목 종합 평가를 쓴다</li>
 * </ol>
 * AI 호출 메서드에는 트랜잭션을 걸지 않는다 (수십 초 동안 DB 커넥션을 붙잡지 않게). 예산은 호출마다 예약 → 정산한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutiveInterviewService {

    private final ExecutiveInterviewTransactions transactions;
    private final AiBudgetService aiBudgetService;
    private final Optional<ExecutiveInterviewClient> executiveInterviewClient;

    public ExecutiveInterviewResponse start(Long memberId, StartExecutiveInterviewRequest request) {
        requireClient();
        return transactions.start(memberId, request);
    }

    public List<ExecutiveInterviewListItemResponse> list(Long memberId) {
        return transactions.list(memberId);
    }

    public ExecutiveInterviewResponse find(Long memberId, Long interviewId) {
        return transactions.find(memberId, interviewId);
    }

    public ExecutiveInterviewResponse answer(Long memberId, Long interviewId, Long turnId, ExecutiveAnswerRequest request) {
        ExecutiveInterviewClient client = requireClient();
        String maskedAnswer = PersonalInfoMasker.mask(request.answer().strip()); // 연락처 등은 저장·전송 전에 가린다
        ExecutiveInterviewTransactions.EvaluationJob job = transactions.claimAnswer(memberId, interviewId, turnId, maskedAnswer, request.isSpoken());

        AiUsageMeter usageMeter;
        try {
            usageMeter = aiBudgetService.reserve(memberId, AiFeature.EXECUTIVE_TURN); // 예산이 모자라면 여기서 거절
        } catch (RuntimeException budgetRejected) {
            transactions.release(interviewId);
            throw budgetRejected;
        }

        AnswerEvaluationOutput evaluation;
        try {
            evaluation = transactions.sanitize(client.evaluateAnswer(job.input(), usageMeter));
        } catch (AiReviewUnavailableException aiUnavailable) {
            log.warn("임원 면접 답변 평가 실패 interviewId={}: {}", interviewId, aiUnavailable.getMessage());
            transactions.release(interviewId);
            throw new BusinessException(ErrorCode.EXECUTIVE_AI_FAILED);
        } catch (RuntimeException unexpected) {
            transactions.release(interviewId);
            throw unexpected;
        } finally {
            aiBudgetService.settle(usageMeter);
        }
        return transactions.saveAnswer(job, maskedAnswer, evaluation, checkExample(memberId, client, job, evaluation));
    }

    /**
     * 추천 답변을 같은 기준표로 한 번 더 채점한다 (지원자가 그대로 답했다고 보고).
     * 예산이 모자라거나 AI 가 실패하면 검증 없이 넘어간다: 답변 평가 자체는 이미 끝났으므로 저장은 막지 않는다.
     */
    private ExampleCheckOutput checkExample(Long memberId, ExecutiveInterviewClient client, ExecutiveInterviewTransactions.EvaluationJob job,
                                            AnswerEvaluationOutput evaluation) {
        if (evaluation.improvedAnswerExample() == null || evaluation.improvedAnswerExample().isBlank()) {
            return null;
        }
        AiUsageMeter usageMeter;
        try {
            usageMeter = aiBudgetService.reserve(memberId, AiFeature.EXECUTIVE_EXAMPLE_CHECK);
        } catch (RuntimeException budgetRejected) {
            log.info("추천 답변 검증 생략 (예산) interviewId={}", job.interviewId());
            return null;
        }
        try {
            return client.checkExample(job.input(), evaluation, usageMeter);
        } catch (RuntimeException checkFailed) {
            log.warn("추천 답변 검증 실패 interviewId={}: {}", job.interviewId(), checkFailed.getMessage());
            return null;
        } finally {
            aiBudgetService.settle(usageMeter);
        }
    }

    public ExecutiveInterviewResponse next(Long memberId, Long interviewId) {
        return transactions.proceed(memberId, interviewId);
    }

    /**
     * 면접을 끝내고 종합 평가를 받는다.
     * AI 예산이 다 떨어졌으면 서버가 계산한 점수만으로 끝낸다 (면접이 영원히 안 끝나는 일이 없게).
     * AI 가 일시적으로 실패하면 끝내지 않고 오류를 돌려 다시 시도할 수 있게 한다.
     */
    public ExecutiveInterviewResponse finish(Long memberId, Long interviewId) {
        ExecutiveInterviewClient client = requireClient();
        ExecutiveInterviewTransactions.FinishJob job = transactions.claimFinish(memberId, interviewId);

        AiUsageMeter usageMeter;
        try {
            usageMeter = aiBudgetService.reserve(memberId, AiFeature.EXECUTIVE_REPORT);
        } catch (BusinessException budgetRejected) {
            if (budgetRejected.getErrorCode() == ErrorCode.AI_BUDGET_EXCEEDED || budgetRejected.getErrorCode() == ErrorCode.AI_SERVICE_BUDGET_EXCEEDED) {
                return transactions.saveFinish(job, null, budgetRejected.getErrorCode().getMessage() + " 점수는 서버가 계산한 값입니다.", null);
            }
            transactions.release(interviewId);
            throw budgetRejected;
        } catch (RuntimeException unexpected) {
            transactions.release(interviewId);
            throw unexpected;
        }

        FinalReportOutput narrative;
        try {
            narrative = client.writeFinalReport(job.input(), usageMeter);
        } catch (AiReviewUnavailableException aiUnavailable) {
            log.warn("임원 면접 종합 평가 실패 interviewId={}: {}", interviewId, aiUnavailable.getMessage());
            transactions.release(interviewId);
            throw new BusinessException(ErrorCode.EXECUTIVE_AI_FAILED);
        } catch (RuntimeException unexpected) {
            transactions.release(interviewId);
            throw unexpected;
        } finally {
            aiBudgetService.settle(usageMeter);
        }
        return transactions.saveFinish(job, narrative, null, client.modelName());
    }

    private ExecutiveInterviewClient requireClient() {
        return executiveInterviewClient.orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_AI_NOT_CONFIGURED));
    }
}
