package com.interviewcoach.domain.feedback.application;

import com.interviewcoach.domain.feedback.domain.AiFeedback;
import com.interviewcoach.domain.feedback.domain.AiFeedbackRepository;
import com.interviewcoach.domain.feedback.dto.AiFeedbackResponse;
import com.interviewcoach.domain.feedback.infrastructure.AnswerReviewInput;
import com.interviewcoach.domain.feedback.infrastructure.AnswerReviewOutput;
import com.interviewcoach.domain.practice.domain.AnswerRecord;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.privacy.PersonalInfoMasker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 첨삭의 "DB 작업" 부분만 모은 컴포넌트.
 *
 * <p>왜 서비스와 나눴나? 스프링 @Transactional 은 프록시로 동작하므로, 같은 클래스 안에서 this.save() 처럼 부르면
 * 트랜잭션이 적용되지 않는다(자기 호출 문제). AI 호출(느린 외부 API)은 트랜잭션 밖에서 하고,
 * 앞뒤의 조회·저장만 이 빈을 통해 짧은 트랜잭션으로 처리한다.
 */
@Component
@RequiredArgsConstructor
public class AiFeedbackTransactions {

    private final AnswerRecordRepository answerRecordRepository;
    private final AiFeedbackRepository aiFeedbackRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final Clock applicationClock;

    @Transactional(readOnly = true)
    public AnswerReviewInput loadReviewInput(Long memberId, Long answerRecordId) {
        AnswerRecord answerRecord = answerRecordRepository.findByIdAndMemberId(answerRecordId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANSWER_NOT_FOUND));
        if (!answerRecord.isSubjective()) {
            throw new BusinessException(ErrorCode.ANSWER_MODE_MISMATCH); // 객관식은 해설로 충분 → AI 비용을 쓰지 않는다
        }
        Question question = answerRecord.getQuestion();
        List<String> keyConcepts = question.getKeywordGroups().stream()
                .filter(keywordGroup -> !keywordGroup.isEmpty())
                .map(keywordGroup -> keywordGroup.get(0))
                .toList();
        return new AnswerReviewInput(question.getCategory().getDisplayName(), question.getTopic(), question.getInterviewerQuestion(),
                question.getModelAnswer(), keyConcepts, PersonalInfoMasker.mask(answerRecord.getAnswerText())); // 외부(AI)로 나가기 전에 연락처 등을 가린다
    }

    @Transactional
    public AiFeedbackResponse saveFeedback(Long memberId, Long answerRecordId, AnswerReviewOutput reviewOutput, String modelName) {
        AnswerRecord answerRecord = answerRecordRepository.findByIdAndMemberId(answerRecordId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANSWER_NOT_FOUND));
        var alreadySavedFeedback = aiFeedbackRepository.findByAnswerRecordIdAndMemberId(answerRecordId, memberId);
        if (alreadySavedFeedback.isPresent()) {
            // 같은 답변에 대한 요청이 거의 동시에 두 번 들어온 경우: 먼저 저장된 것을 쓴다
            return AiFeedbackResponse.from(alreadySavedFeedback.get());
        }
        AiFeedback savedFeedback = aiFeedbackRepository.save(AiFeedback.create(answerRecordId, memberId, reviewOutput.score(),
                reviewOutput.summary(), reviewOutput.strengths(), reviewOutput.improvements(), reviewOutput.missingConcepts(),
                reviewOutput.improvedAnswer(), reviewOutput.followUpQuestion(), modelName));

        // 변경 감지(dirty checking)로 커밋 시점에 UPDATE 된다 — save() 를 다시 부를 필요가 없다
        answerRecord.applyAiScore(savedFeedback.getScore());
        questionProgressRepository.findByMemberIdAndQuestionId(memberId, answerRecord.getQuestion().getId())
                .ifPresent(progress -> progress.correctLatestScoreWithAi(
                        answerRecord.getKeywordScore(), savedFeedback.getScore(), LocalDateTime.now(applicationClock)));
        return AiFeedbackResponse.from(savedFeedback);
    }
}
