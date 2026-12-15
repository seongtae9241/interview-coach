package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.AnswerRecord;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.dto.AnswerDetailResponse;
import com.interviewcoach.domain.practice.dto.AnswerHistoryItemResponse;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 지금까지 한 답변을 모아 보는 기능 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnswerHistoryService {

    private static final int HISTORY_PAGE_SIZE = 20;

    private final AnswerRecordRepository answerRecordRepository;
    private final QuestionRepository questionRepository;

    public Page<AnswerHistoryItemResponse> searchHistory(Long memberId, QuestionCategory category, AnswerMode answerMode, int pageNumber) {
        return answerRecordRepository.searchHistory(memberId, category, answerMode, PageRequest.of(Math.max(pageNumber, 0), HISTORY_PAGE_SIZE))
                .map(AnswerHistoryItemResponse::from);
    }

    public AnswerDetailResponse findAnswerDetail(Long memberId, Long answerRecordId) {
        AnswerRecord answerRecord = answerRecordRepository.findByIdAndMemberId(answerRecordId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ANSWER_NOT_FOUND));
        Question question = questionRepository.findWithChoicesById(answerRecord.getQuestion().getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
        boolean multipleChoice = !answerRecord.isSubjective();

        return new AnswerDetailResponse(answerRecord.getId(), question.getId(), question.getCategory().getDisplayName(),
                question.getTopic(), question.getInterviewerQuestion(), answerRecord.getAnswerMode().name(),
                answerRecord.getSelectedChoiceContent(), answerRecord.getCorrect(),
                multipleChoice ? question.getCorrectChoice().getContent() : null,
                multipleChoice ? question.getChoiceExplanation() : null,
                answerRecord.getAnswerText(), answerRecord.getKeywordScore(), answerRecord.getAiScore(),
                answerRecord.getMatchedKeywords(), answerRecord.getMissingKeywords(), question.getModelAnswer(),
                question.getFollowUpQuestions(), answerRecord.getAnsweredAt());
    }
}
