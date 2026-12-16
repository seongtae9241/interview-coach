package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.global.common.StringListJsonConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 내가 한 답변 하나의 기록. "내가 이때까지 답변했던 내용"을 모아 보는 화면과 약점 분석의 원천 데이터다.
 * 객관식이면 고른 보기와 정답 여부, 주관식이면 답변 원문과 키워드 채점 결과(+ 나중에 AI 점수)를 가진다.
 */
@Getter
@Entity
@Table(name = "answer_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AnswerRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    /** 어느 면접 세션에서 답했는지 (세션 밖 연습이면 null) */
    @Column(name = "session_id")
    private Long sessionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer_mode", nullable = false, length = 20)
    private AnswerMode answerMode;

    // ── 객관식 ──────────────────────────────
    @Column(name = "selected_choice_id")
    private Long selectedChoiceId;

    /** 시드가 바뀌어 보기가 교체돼도 당시 고른 문장을 볼 수 있도록 원문을 남긴다 */
    @Column(name = "selected_choice_content", columnDefinition = "text")
    private String selectedChoiceContent;

    @Column(name = "is_correct")
    private Boolean correct;

    // ── 주관식 ──────────────────────────────
    @Column(name = "answer_text", columnDefinition = "text")
    private String answerText;

    /** 키워드 기반 점수 (0~100). AI 없이도 즉시 나오는 1차 점수 */
    @Column(name = "keyword_score")
    private Integer keywordScore;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "matched_keywords", columnDefinition = "text")
    private List<String> matchedKeywords = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "missing_keywords", columnDefinition = "text")
    private List<String> missingKeywords = new ArrayList<>();

    /** AI 첨삭 점수 (받았을 때만) — 리포트에서는 AI 점수가 있으면 그것을 우선한다 */
    @Column(name = "ai_score")
    private Integer aiScore;

    @Column(name = "answered_at", nullable = false)
    private LocalDateTime answeredAt;

    public static AnswerRecord ofMultipleChoice(Long memberId, Question question, Long sessionId, Long selectedChoiceId,
                                                String selectedChoiceContent, boolean correct, LocalDateTime answeredAt) {
        AnswerRecord answerRecord = new AnswerRecord();
        answerRecord.memberId = memberId;
        answerRecord.question = question;
        answerRecord.sessionId = sessionId;
        answerRecord.answerMode = AnswerMode.MULTIPLE_CHOICE;
        answerRecord.selectedChoiceId = selectedChoiceId;
        answerRecord.selectedChoiceContent = selectedChoiceContent;
        answerRecord.correct = correct;
        answerRecord.answeredAt = answeredAt;
        return answerRecord;
    }

    public static AnswerRecord ofSubjective(Long memberId, Question question, Long sessionId, String answerText,
                                            KeywordGradingResult gradingResult, LocalDateTime answeredAt) {
        AnswerRecord answerRecord = new AnswerRecord();
        answerRecord.memberId = memberId;
        answerRecord.question = question;
        answerRecord.sessionId = sessionId;
        answerRecord.answerMode = AnswerMode.SUBJECTIVE;
        answerRecord.answerText = answerText;
        answerRecord.keywordScore = gradingResult.score();
        answerRecord.matchedKeywords = new ArrayList<>(gradingResult.matchedKeywords());
        answerRecord.missingKeywords = new ArrayList<>(gradingResult.missingKeywords());
        answerRecord.answeredAt = answeredAt;
        return answerRecord;
    }

    public void applyAiScore(int aiScore) {
        this.aiScore = aiScore;
    }

    public boolean isSubjective() {
        return answerMode == AnswerMode.SUBJECTIVE;
    }

    /** 주관식에서 이 점수 미만이면 오답 노트에 올린다 (약점 리포트의 '아쉬운 답변' 기준과 같다) */
    public static final int WRONG_SUBJECTIVE_SCORE_THRESHOLD = 60;

    /**
     * 오답인지: 객관식은 틀렸을 때, 주관식은 대표 점수가 60점 미만일 때.
     * 아직 채점 점수가 없는 주관식은 오답으로 보지 않는다.
     */
    public boolean isWrong() {
        if (!isSubjective()) {
            return Boolean.FALSE.equals(correct);
        }
        Integer effectiveScore = getEffectiveScore();
        return effectiveScore != null && effectiveScore < WRONG_SUBJECTIVE_SCORE_THRESHOLD;
    }

    /** 리포트용 대표 점수: AI 점수가 있으면 AI, 없으면 키워드 점수 */
    public Integer getEffectiveScore() {
        return aiScore != null ? aiScore : keywordScore;
    }
}
