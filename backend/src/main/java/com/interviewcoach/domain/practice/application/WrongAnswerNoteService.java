package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.AnswerRecord;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.dto.WrongAnswerNoteResponse;
import com.interviewcoach.domain.practice.dto.WrongAnswerNoteResponse.WrongAnswerItem;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 오답 노트: 한 번이라도 틀린 질문을 모아 보여 주고, 다시 풀 수 있게 한다.
 *
 * <ul>
 *   <li>오답 = 객관식에서 틀렸거나, 주관식 점수가 60점 미만 ({@link AnswerRecord#isWrong()})</li>
 *   <li>그 질문의 가장 최근 답변이 오답이 아니면 "다시 맞힘(극복)" 으로 표시한다</li>
 *   <li>기본 목록은 아직 극복하지 못한 질문만, 최근에 틀린 순서로 보여 준다</li>
 * </ul>
 * 답변 기록은 회원당 수백~수천 건 수준이라 한 번에 읽어 메모리에서 질문별로 묶는다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WrongAnswerNoteService {

    private static final int ANSWER_PREVIEW_LENGTH = 80;

    private final AnswerRecordRepository answerRecordRepository;

    public WrongAnswerNoteResponse findWrongAnswerNote(Long memberId, QuestionCategory category, boolean includeResolved) {
        List<WrongAnswerItem> allWrongItems = groupAnswersByQuestion(memberId).values().stream()
                .map(this::toWrongAnswerItem)
                .filter(item -> item != null)
                .sorted(Comparator.comparing(WrongAnswerItem::lastWrongAt).reversed())
                .toList();

        int unresolvedCount = (int) allWrongItems.stream().filter(item -> !item.resolved()).count();
        List<WrongAnswerItem> shownItems = allWrongItems.stream()
                .filter(item -> includeResolved || !item.resolved())
                .filter(item -> category == null || item.category().equals(category.name()))
                .toList();
        return new WrongAnswerNoteResponse(allWrongItems.size(), unresolvedCount, shownItems);
    }

    /** 오답 다시 풀기에 쓸, 아직 극복하지 못한 오답 질문 id */
    public Set<Long> findUnresolvedWrongQuestionIds(Long memberId) {
        return groupAnswersByQuestion(memberId).values().stream()
                .map(this::toWrongAnswerItem)
                .filter(item -> item != null && !item.resolved())
                .map(WrongAnswerItem::questionId)
                .collect(Collectors.toSet());
    }

    /** 질문 id → 그 질문에 한 답변들 (오래된 것부터) */
    private Map<Long, List<AnswerRecord>> groupAnswersByQuestion(Long memberId) {
        return answerRecordRepository.findAllWithQuestionByMemberId(memberId).stream()
                .sorted(Comparator.comparing(AnswerRecord::getAnsweredAt).thenComparing(AnswerRecord::getId))
                .collect(Collectors.groupingBy(answer -> answer.getQuestion().getId(), LinkedHashMap::new, Collectors.toList()));
    }

    /** 한 질문의 답변들로 오답 노트 한 줄을 만든다. 한 번도 틀린 적 없으면 null */
    private WrongAnswerItem toWrongAnswerItem(List<AnswerRecord> answersOfQuestion) {
        List<AnswerRecord> wrongAnswers = answersOfQuestion.stream().filter(AnswerRecord::isWrong).toList();
        if (wrongAnswers.isEmpty()) {
            return null;
        }
        AnswerRecord lastWrongAnswer = wrongAnswers.get(wrongAnswers.size() - 1);
        AnswerRecord latestAnswer = answersOfQuestion.get(answersOfQuestion.size() - 1);
        Question question = lastWrongAnswer.getQuestion();

        return new WrongAnswerItem(question.getId(), question.getCode(), question.getCategory().name(),
                question.getCategory().getDisplayName(), question.getTopic(), question.getInterviewerQuestion(),
                question.getDifficulty(), wrongAnswers.size(), lastWrongAnswer.getId(), lastWrongAnswer.getAnswerMode().name(),
                previewOf(lastWrongAnswer), lastWrongAnswer.getEffectiveScore(), lastWrongAnswer.getAnsweredAt(),
                !latestAnswer.isWrong(), latestAnswer.getAnsweredAt());
    }

    /** 내가 틀렸을 때 고른 보기 / 쓴 답변 앞부분 */
    private String previewOf(AnswerRecord wrongAnswer) {
        String text = wrongAnswer.isSubjective() ? wrongAnswer.getAnswerText() : wrongAnswer.getSelectedChoiceContent();
        if (text == null) {
            return "";
        }
        String singleLine = text.replaceAll("\\s+", " ").trim();
        return singleLine.length() > ANSWER_PREVIEW_LENGTH ? singleLine.substring(0, ANSWER_PREVIEW_LENGTH) + "…" : singleLine;
    }
}
