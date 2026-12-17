package com.interviewcoach.domain.executive.application;

import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExampleCheckOutput;

import java.util.List;

/**
 * 추천 답변을 같은 기준표로 다시 채점한 결과와, 그래서 지원자에게 보여 줄지.
 * 평가 JSON 에 {@value #JSON_FIELD} 로 함께 저장한다 (AI 가 쓰는 출력 스키마와는 따로).
 *
 * @param score            다시 채점한 점수. 검증하지 못했으면 null
 * @param mismatch         추천할 때 스스로 예상한 점수 - 다시 채점한 점수 (예상이 없으면 null)
 * @param shown            지원자에게 보여 주는지
 * @param hiddenReason     보여 주지 않는 이유
 */
public record ExampleVerification(Integer score, Integer mismatch, List<String> deductions, List<String> unsupportedFacts,
                                  String reason, boolean shown, String hiddenReason) {

    public static final String JSON_FIELD = "exampleVerification";
    /** 예상 점수와 검증 점수가 이만큼 넘게 다르면 기록해 둔다 (생성·채점 기준이 어긋났다는 신호) */
    public static final int NOTABLE_MISMATCH = 8;

    static final String HIDDEN_UNSUPPORTED = "추천 답변에 지원자가 말하지 않은 사실이 들어가 있어 보여 주지 않습니다. 아래 질문에 답할 내용을 직접 넣어 다시 답해 보세요.";
    static final String HIDDEN_NOT_BETTER = "같은 기준으로 다시 채점해 보니 추천 답변이 지금 답변보다 낫지 않아 보여 주지 않습니다.";

    /**
     * 추천 답변을 보여 줄지 정한다.
     * <ul>
     *   <li>추천 답변이 없으면 → null (보여 줄 것 없음)</li>
     *   <li>검증하지 못했으면(예산·AI 오류) → 보여 주되 검증 점수 없음</li>
     *   <li>지어낸 사실이 있으면 → 숨김</li>
     *   <li>다시 채점한 점수가 지금 답변 점수보다 낮으면 → 숨김 (추천할 이유가 없다)</li>
     * </ul>
     */
    static ExampleVerification decide(AnswerEvaluationOutput evaluation, ExampleCheckOutput check) {
        if (evaluation.improvedAnswerExample() == null || evaluation.improvedAnswerExample().isBlank()) {
            return null;
        }
        if (check == null) {
            return new ExampleVerification(null, null, List.of(), List.of(), null, true, null);
        }
        int score = Math.max(0, Math.min(100, check.score()));
        Integer expected = evaluation.exampleCheck() == null ? null : evaluation.exampleCheck().expectedScore();
        Integer mismatch = expected == null ? null : expected - score;
        List<String> unsupported = check.unsupportedFacts() == null ? List.of()
                : check.unsupportedFacts().stream().filter(fact -> fact != null && !fact.isBlank()).toList();
        List<String> deductions = check.deductions() == null ? List.of() : check.deductions().stream().filter(item -> item != null && !item.isBlank()).toList();
        if (!unsupported.isEmpty()) {
            return new ExampleVerification(score, mismatch, deductions, unsupported, check.reason(), false, HIDDEN_UNSUPPORTED);
        }
        if (score < evaluation.score()) {
            return new ExampleVerification(score, mismatch, deductions, unsupported, check.reason(), false, HIDDEN_NOT_BETTER);
        }
        return new ExampleVerification(score, mismatch, deductions, unsupported, check.reason(), true, null);
    }
}
