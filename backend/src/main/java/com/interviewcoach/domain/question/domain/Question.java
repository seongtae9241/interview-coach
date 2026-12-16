package com.interviewcoach.domain.question.domain;

import com.interviewcoach.global.common.KeywordGroupsJsonConverter;
import com.interviewcoach.global.common.StringListJsonConverter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 면접 질문 (애그리거트 루트). 보기(QuestionChoice)는 질문을 통해서만 만들고 바꾼다.
 *
 * <p>한 질문이 객관식·주관식 두 모드를 모두 가진다.
 * 처음엔 보기 4개로 개념을 떠올리게 하고, 맞히고 나면 같은 질문을 주관식으로 다시 물어 말로 설명하게 한다.
 */
@Getter
@Entity
@Table(name = "question")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question {

    /**
     * 시퀀스로 id 를 미리 50개씩 받아 두어, 시드 저장 시 INSERT 를 묶음(batch)으로 보낼 수 있게 한다.
     * (IDENTITY 는 한 행마다 DB 왕복이 필요해서, 서버와 DB 가 멀면 시드 513문항 저장에 수 분이 걸렸다)
     */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_id_generator")
    @SequenceGenerator(name = "question_id_generator", sequenceName = "question_seq", allocationSize = 50)
    private Long id;

    /** 시드 파일의 고유 코드 (예: JAVA-001). 시드를 다시 읽을 때 같은 질문을 찾는 기준 */
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QuestionCategory category;

    /** 짧은 주제명 (예: "JVM 메모리 구조") */
    @Column(nullable = false, length = 100)
    private String topic;

    /** 1 기본 · 2 1~3년차 필수 · 3 심화 */
    @Column(nullable = false)
    private int difficulty;

    /** 면접 출제 빈도: 3 단골 · 2 자주 · 1 가끔. 중요도가 높을수록 모의 면접에 더 자주 뽑힌다 */
    @Column(nullable = false)
    private int importance;

    /** 중요도를 무엇으로 정했나: PUBLIC_SOURCES(공개 질문 모음 등장 횟수) · AI_ESTIMATE(자료 부족으로 AI 추정) */
    @Column(name = "importance_basis", nullable = false, length = 20)
    private String importanceBasis;

    /** 이 질문이 실린 공개 기술면접 질문 모음(GitHub 저장소 "owner/repo") 목록. 중요도의 근거로 화면에 보여 준다 */
    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "frequency_sources", nullable = false, columnDefinition = "text")
    private List<String> frequencySources = new ArrayList<>();

    /** 면접관이 실제로 묻는 말투의 질문 문장 */
    @Column(name = "interviewer_question", nullable = false, columnDefinition = "text")
    private String interviewerQuestion;

    /** 객관식 해설 */
    @Column(name = "choice_explanation", nullable = false, columnDefinition = "text")
    private String choiceExplanation;

    /** 면접에서 말하듯 쓴 모범 답변 */
    @Column(name = "model_answer", nullable = false, columnDefinition = "text")
    private String modelAnswer;

    /** 주관식 채점용 핵심 개념 (개념 하나 = 동의어 묶음 하나) */
    @Convert(converter = KeywordGroupsJsonConverter.class)
    @Column(name = "keyword_groups", nullable = false, columnDefinition = "text")
    private List<List<String>> keywordGroups = new ArrayList<>();

    /** 이어질 수 있는 꼬리질문 */
    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "follow_up_questions", nullable = false, columnDefinition = "text")
    private List<String> followUpQuestions = new ArrayList<>();

    /** 출처·근거 메모 (어떤 영상/자료에서 자주 나온 주제인지). 링크가 여러 개라 길이 제한 없이 text 로 둔다 */
    @Column(columnDefinition = "text")
    private String source;

    /** 시드 내용 지문. 시드 파일이 바뀌었을 때만 DB 를 갱신하려고 저장한다 */
    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<QuestionChoice> choices = new ArrayList<>();

    private Question(String code) {
        this.code = code;
    }

    public static Question withCode(String code) {
        return new Question(code);
    }

    /**
     * 시드 내용으로 질문을 채우거나 갱신한다.
     * 보기는 통째로 갈아 끼운다 (답변 기록에는 고른 보기 문장을 따로 남기므로 과거 기록은 깨지지 않는다).
     */
    public void applySeedContent(QuestionCategory category, String topic, int difficulty, int importance,
                                 String importanceBasis, List<String> frequencySources, String interviewerQuestion,
                                 String choiceExplanation, String modelAnswer, List<List<String>> keywordGroups,
                                 List<String> followUpQuestions, String source, List<SeedChoice> seedChoices, String contentHash) {
        this.category = category;
        this.topic = topic;
        this.difficulty = difficulty;
        this.importance = importance;
        this.importanceBasis = importanceBasis;
        this.frequencySources = new ArrayList<>(frequencySources);
        this.interviewerQuestion = interviewerQuestion;
        this.choiceExplanation = choiceExplanation;
        this.modelAnswer = modelAnswer;
        this.keywordGroups = new ArrayList<>(keywordGroups);
        this.followUpQuestions = new ArrayList<>(followUpQuestions);
        this.source = source;
        this.contentHash = contentHash;

        this.choices.clear();
        for (int choiceIndex = 0; choiceIndex < seedChoices.size(); choiceIndex++) {
            SeedChoice seedChoice = seedChoices.get(choiceIndex);
            this.choices.add(new QuestionChoice(this, seedChoice.content(), seedChoice.correct(), choiceIndex));
        }
    }

    public Optional<QuestionChoice> findChoice(Long choiceId) {
        return choices.stream().filter(choice -> choice.getId().equals(choiceId)).findFirst();
    }

    public QuestionChoice getCorrectChoice() {
        return choices.stream().filter(QuestionChoice::isCorrect).findFirst()
                .orElseThrow(() -> new IllegalStateException("정답 보기가 없는 질문입니다: " + code));
    }

    /** 보기 생성에 필요한 값만 담은 작은 값 객체 */
    public record SeedChoice(String content, boolean correct) {
    }
}
