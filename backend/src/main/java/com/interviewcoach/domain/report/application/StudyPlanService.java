package com.interviewcoach.domain.report.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.aiusage.application.AiBudgetService;
import com.interviewcoach.domain.aiusage.domain.AiFeature;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.feedback.domain.StudyPlan;
import com.interviewcoach.domain.feedback.domain.StudyPlanRepository;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewClient;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewUnavailableException;
import com.interviewcoach.domain.feedback.infrastructure.StudyPlanInput;
import com.interviewcoach.domain.feedback.infrastructure.StudyPlanOutput;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.report.dto.StudyPlanResponse;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.privacy.PersonalInfoMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 약점 리포트를 바탕으로 "무엇부터 공부할지" 계획을 만든다.
 * AI 키가 있으면 Claude 가 실제 답변을 읽고 계획을 쓰고, 없으면 통계 기반 기본 계획을 만든다.
 * 같은 계획을 짧은 시간에 반복 생성하지 않도록 1시간 안의 최근 계획은 그대로 돌려준다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudyPlanService {

    private static final Duration PLAN_REUSE_WINDOW = Duration.ofHours(1);

    private final WeaknessReportService weaknessReportService;
    private final StudyPlanRepository studyPlanRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final AiBudgetService aiBudgetService;
    private final Optional<AiReviewClient> aiReviewClient;
    private final ObjectMapper objectMapper;
    private final Clock applicationClock;

    @Transactional(readOnly = true)
    public Optional<StudyPlanResponse> findLatestPlan(Long memberId) {
        return studyPlanRepository.findFirstByMemberIdOrderByCreatedAtDesc(memberId).map(this::toResponse);
    }

    /** 트랜잭션 없이: AI 응답 대기 중 DB 커넥션을 붙잡지 않는다 (조회·저장은 각 리포지토리 호출 단위로 짧게) */
    public StudyPlanResponse createPlan(Long memberId) {
        WeaknessReportResponse weaknessReport = weaknessReportService.buildReport(memberId);
        if (aiReviewClient.isEmpty()) {
            return new StudyPlanResponse(buildRuleBasedPlan(weaknessReport), "RULE", null, LocalDateTime.now(applicationClock));
        }

        Optional<StudyPlanResponse> recentPlan = findLatestPlan(memberId)
                .filter(plan -> plan.createdAt().isAfter(LocalDateTime.now(applicationClock).minus(PLAN_REUSE_WINDOW)));
        if (recentPlan.isPresent()) {
            return recentPlan.get();
        }
        StudyPlanInput studyPlanInput = buildStudyPlanInput(weaknessReport, memberId);
        AiUsageMeter usageMeter = aiBudgetService.reserve(memberId, AiFeature.STUDY_PLAN); // 예산이 모자라면 여기서 거절

        try {
            AiReviewClient availableClient = aiReviewClient.get();
            StudyPlanOutput planOutput = availableClient.createStudyPlan(studyPlanInput, usageMeter);
            StudyPlan savedPlan = studyPlanRepository.save(StudyPlan.create(memberId, objectMapper.writeValueAsString(planOutput), availableClient.modelName()));
            return toResponse(savedPlan);
        } catch (AiReviewUnavailableException aiUnavailable) {
            log.warn("AI 학습 계획 생성 실패 memberId={}: {}", memberId, aiUnavailable.getMessage());
            throw new BusinessException(ErrorCode.AI_TEMPORARILY_UNAVAILABLE);
        } catch (JsonProcessingException serializationFailure) {
            throw new IllegalStateException("학습 계획 저장 실패", serializationFailure);
        } finally {
            aiBudgetService.settle(usageMeter);
        }
    }

    private StudyPlanInput buildStudyPlanInput(WeaknessReportResponse weaknessReport, Long memberId) {
        List<String> categoryStatLines = weaknessReport.categoryStats().stream()
                .filter(categoryStat -> categoryStat.multipleChoiceAttempts() + categoryStat.subjectiveAttempts() > 0)
                .map(categoryStat -> "%s: 객관식 정답률 %s, 주관식 평균 %s, 등급 %s".formatted(categoryStat.displayName(),
                        categoryStat.multipleChoiceAccuracy() == null ? "-" : categoryStat.multipleChoiceAccuracy() + "%",
                        categoryStat.subjectiveAverageScore() == null ? "-" : categoryStat.subjectiveAverageScore() + "점",
                        categoryStat.level()))
                .toList();
        List<String> missedConcepts = weaknessReport.frequentlyMissedConcepts().stream()
                .map(missedConcept -> missedConcept.concept() + "(" + missedConcept.missedCount() + "회)")
                .toList();
        List<StudyPlanInput.WeakAnswer> weakAnswers = weaknessReport.regretfulAnswers().stream()
                .limit(5)
                .map(regretful -> answerRecordRepository.findByIdAndMemberId(regretful.answerRecordId(), memberId)
                        .map(answer -> new StudyPlanInput.WeakAnswer(regretful.topic(), answer.getQuestion().getInterviewerQuestion(),
                                PersonalInfoMasker.mask(answer.getAnswerText()), regretful.score())) // 외부(AI)로 나가기 전에 연락처 등을 가린다
                        .orElse(null))
                .filter(java.util.Objects::nonNull)
                .toList();
        return new StudyPlanInput(categoryStatLines.isEmpty() ? List.of("(아직 기록 없음)") : categoryStatLines, missedConcepts, weakAnswers);
    }

    /** AI 없이 만드는 기본 계획: 약한 분야 → 자주 빠뜨린 개념 → 7일 일정 */
    private StudyPlanOutput buildRuleBasedPlan(WeaknessReportResponse weaknessReport) {
        List<WeaknessReportResponse.CategoryStat> weakestCategories = weaknessReport.categoryStats().stream()
                .filter(categoryStat -> !"기록 부족".equals(categoryStat.level()))
                .sorted(Comparator.comparingInt(this::categoryStrength))
                .limit(3)
                .toList();
        List<StudyPlanOutput.FocusTopic> focusTopics = new ArrayList<>();
        for (WeaknessReportResponse.CategoryStat weakCategory : weakestCategories) {
            focusTopics.add(new StudyPlanOutput.FocusTopic(weakCategory.displayName(),
                    "객관식 정답률 %s, 주관식 평균 %s".formatted(
                            weakCategory.multipleChoiceAccuracy() == null ? "-" : weakCategory.multipleChoiceAccuracy() + "%",
                            weakCategory.subjectiveAverageScore() == null ? "-" : weakCategory.subjectiveAverageScore() + "점"),
                    "질문 은행에서 이 분야 모범답안을 소리 내어 읽고, 핵심 키워드를 넣어 1분 안에 말하는 연습을 하세요."));
        }
        weaknessReport.frequentlyMissedConcepts().stream().limit(Math.max(0, 5 - focusTopics.size()))
                .forEach(missedConcept -> focusTopics.add(new StudyPlanOutput.FocusTopic(missedConcept.concept(),
                        "주관식 답변에서 " + missedConcept.missedCount() + "번 빠뜨렸습니다.",
                        "이 개념의 정의 → 왜 필요한지 → 실무 예시 순서로 세 문장을 만들어 두세요.")));

        String diagnosis = weaknessReport.totalAnswerCount() == 0
                ? "아직 답변 기록이 없습니다. 먼저 모의 면접을 몇 번 진행해 보세요."
                : "지금까지 %d개의 답변을 했고, 객관식 정답률은 %s, 주관식 평균은 %s입니다.".formatted(weaknessReport.totalAnswerCount(),
                weaknessReport.multipleChoiceAccuracy() == null ? "-" : weaknessReport.multipleChoiceAccuracy() + "%",
                weaknessReport.subjectiveAverageScore() == null ? "-" : weaknessReport.subjectiveAverageScore() + "점");
        List<String> sevenDayPlan = new ArrayList<>();
        for (int dayNumber = 1; dayNumber <= 7; dayNumber++) {
            String todayFocus = focusTopics.isEmpty() ? "전체 분야" : focusTopics.get((dayNumber - 1) % focusTopics.size()).topic();
            sevenDayPlan.add("%d일차: %s 집중 — 복습 대기 질문 먼저, 그다음 새 질문 5개".formatted(dayNumber, todayFocus));
        }
        return new StudyPlanOutput(diagnosis, focusTopics,
                List.of("결론을 먼저 한 문장으로 말하고 근거를 붙이세요.", "개념 설명 뒤에 '실제로 프로젝트에서는…' 으로 경험을 한 줄 붙이세요."),
                sevenDayPlan);
    }

    private int categoryStrength(WeaknessReportResponse.CategoryStat categoryStat) {
        int accuracy = categoryStat.multipleChoiceAccuracy() == null ? 100 : categoryStat.multipleChoiceAccuracy();
        int average = categoryStat.subjectiveAverageScore() == null ? 100 : categoryStat.subjectiveAverageScore();
        return Math.min(accuracy, average);
    }

    private StudyPlanResponse toResponse(StudyPlan studyPlan) {
        try {
            return new StudyPlanResponse(objectMapper.readValue(studyPlan.getPlanJson(), StudyPlanOutput.class), "AI",
                    studyPlan.getModelName(), studyPlan.getCreatedAt());
        } catch (JsonProcessingException deserializationFailure) {
            throw new IllegalStateException("저장된 학습 계획을 읽지 못했습니다", deserializationFailure);
        }
    }
}
