package com.interviewcoach.domain.executive.application;

import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.knowledge.Competency;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 면접 총점을 서버에서 계산한다 (AI 가 총점을 "느낌"으로 정하지 않게).
 *
 * <p>계산
 * <ol>
 *   <li>질문마다 AI 가 매긴 역량 점수(1~5)를 역량별로 모아 평균 낸다</li>
 *   <li>평균을 100점 만점으로 바꾼다: 1점 → 20, 3점 → 60, 5점 → 100 (× 20)</li>
 *   <li>평가된 역량들만 프레임워크 가중치로 가중 평균 → 총점</li>
 * </ol>
 * 실전 점수는 질문마다 첫 답변만, 연습 후 점수는 질문마다 가장 점수가 높은 답변으로 계산한다.
 */
@Component
@RequiredArgsConstructor
public class ExecutiveScoreCalculator {

    private final ExecutiveKnowledgeBase knowledgeBase;

    /**
     * @param turnEvaluations 질문마다 (첫 답변 평가, 최고 답변 평가)
     */
    public ScoreResult calculate(List<TurnEvaluations> turnEvaluations) {
        Map<String, double[]> firstSums = new LinkedHashMap<>();   // code → [합계, 개수]
        Map<String, double[]> bestSums = new LinkedHashMap<>();
        for (TurnEvaluations turn : turnEvaluations) {
            accumulate(firstSums, turn.first());
            accumulate(bestSums, turn.best());
        }

        List<CompetencyResult> competencyResults = new ArrayList<>();
        double firstWeighted = 0;
        double bestWeighted = 0;
        double weightTotal = 0;
        for (Competency competency : knowledgeBase.competencies()) {
            double[] first = firstSums.get(competency.code());
            double[] best = bestSums.get(competency.code());
            if (first == null || first[1] == 0) {
                competencyResults.add(new CompetencyResult(competency.code(), competency.name(), null, null, 0));
                continue;
            }
            int firstScore = toHundred(first[0] / first[1]);
            int bestScore = toHundred(best[0] / best[1]);
            competencyResults.add(new CompetencyResult(competency.code(), competency.name(), firstScore, bestScore, (int) first[1]));
            firstWeighted += firstScore * competency.weight();
            bestWeighted += bestScore * competency.weight();
            weightTotal += competency.weight();
        }

        if (weightTotal == 0) { // 역량 점수가 하나도 없으면 답변 점수 평균으로 대신한다
            int firstAverage = (int) Math.round(turnEvaluations.stream().mapToInt(turn -> turn.first().score()).average().orElse(0));
            int bestAverage = (int) Math.round(turnEvaluations.stream().mapToInt(turn -> turn.best().score()).average().orElse(0));
            return new ScoreResult(firstAverage, bestAverage, competencyResults);
        }
        return new ScoreResult((int) Math.round(firstWeighted / weightTotal), (int) Math.round(bestWeighted / weightTotal), competencyResults);
    }

    /** 판정을 내리려면 적어도 이만큼 본 질문에 답해야 한다. 더 적으면 몇 개 역량만 보고 "합격권"이 나올 수 있다 */
    public static final int MIN_MAIN_ANSWERS_FOR_VERDICT = 3;
    public static final String VERDICT_WITHHELD = "판정 보류 (답한 본 질문이 3개 미만)";

    /**
     * 실전 점수 → 판정. 답한 본 질문 수가 너무 적으면 점수가 높아도 판정을 내리지 않는다.
     * @param answeredMainQuestions 답한 본 질문 수. 이 값을 저장하기 전에 끝난 면접은 null (예전처럼 점수로만 판정)
     */
    public static String verdictLabel(int firstAttemptScore, Integer answeredMainQuestions) {
        if (answeredMainQuestions != null && answeredMainQuestions < MIN_MAIN_ANSWERS_FOR_VERDICT) {
            return VERDICT_WITHHELD;
        }
        return verdictLabel(firstAttemptScore);
    }

    /** 실전 점수 → 판정 */
    public static String verdictLabel(int firstAttemptScore) {
        if (firstAttemptScore >= 80) {
            return "합격권";
        }
        if (firstAttemptScore >= 68) {
            return "경계선 (보완하면 합격 가능)";
        }
        if (firstAttemptScore >= 55) {
            return "보완 필요";
        }
        return "준비 부족";
    }

    private void accumulate(Map<String, double[]> sums, AnswerEvaluationOutput evaluation) {
        if (evaluation == null || evaluation.competencyScores() == null) {
            return;
        }
        for (AnswerEvaluationOutput.CompetencyScore competencyScore : evaluation.competencyScores()) {
            if (!knowledgeBase.isCompetency(competencyScore.code())) {
                continue;
            }
            double[] sum = sums.computeIfAbsent(competencyScore.code(), code -> new double[2]);
            sum[0] += Math.max(1, Math.min(5, competencyScore.score()));
            sum[1] += 1;
        }
    }

    private static int toHundred(double averageOutOfFive) {
        return (int) Math.round(Math.max(1, Math.min(5, averageOutOfFive)) * 20);
    }

    public record TurnEvaluations(AnswerEvaluationOutput first, AnswerEvaluationOutput best) {
    }

    public record ScoreResult(int firstAttemptScore, int bestAttemptScore, List<CompetencyResult> competencies) {
    }

    public record CompetencyResult(String code, String name, Integer firstAttemptScore, Integer bestAttemptScore, int observedCount) {
    }
}
