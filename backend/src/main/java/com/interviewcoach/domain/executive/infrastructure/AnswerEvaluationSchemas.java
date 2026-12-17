package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.ArrayList;
import java.util.List;

/**
 * 답변 평가 요청에 실제로 보내는 구조화 출력 스키마.
 *
 * <p>Claude API 는 스키마를 문법(grammar)으로 컴파일하는데, 너무 크면 400 "The compiled grammar is too large" 로 거절한다.
 * 그래서 서버 안에서 쓰는 {@link AnswerEvaluationOutput} 보다 작게 보낸다:
 * 기준표 요소는 핵심·보조를 한 목록(tier 로 구분)에 담고, id 는 서버가 붙이고, 추천 답변 자체 채점은 최상위 필드 두 개로 줄였다.
 * 이 스키마마저 거절되면 {@link Legacy} (기준표 없는 이전 형식, 운영에서 동작 확인됨)로 다시 요청한다.
 */
final class AnswerEvaluationSchemas {

    static final String TIER_CORE = "CORE";

    private AnswerEvaluationSchemas() {
    }

    record Compact(
            @JsonPropertyDescription("먼저 이 질문의 채점 기준표를 정하고 답변을 비춘다. 점수·고칠 점·답변 예시는 모두 이 기준표에서 나와야 한다")
            Rubric rubric,
            @JsonPropertyDescription("이 답변 전체 점수 0~100. 기준표의 핵심 요소 충족도로 정한다 (점수 구간은 지침의 calibration 표). 역량별 점수와 어긋나지 않게")
            int score,
            @JsonPropertyDescription("임원 면접관 입장의 한두 문장 총평 (존댓말)")
            String summary,
            @JsonPropertyDescription("이 답변에서 판단할 근거가 있는 역량만 평가. 근거를 먼저 쓰고 1~5점. 이 답변으로 판단할 수 없는 역량은 넣지 않는다(낮은 점수로 대신하지 않는다)")
            List<AnswerEvaluationOutput.CompetencyScore> competencyScores,
            @JsonPropertyDescription("좋았던 점 1~3개. 답변의 어느 말이 왜 좋았는지 구체적으로")
            List<String> strengths,
            @JsonPropertyDescription("고쳐야 할 점 0~3개: 기준표의 핵심 요소가 빠졌거나(MISSING·PARTIAL) 답변에 실제 문제(과장, 역할 불분명, 부정확한 회사 정보, 핵심 회피)가 있을 때만. 핵심을 다 갖췄으면 빈 배열. 감점 사유와 1:1 로 대응")
            List<String> improvements,
            @JsonPropertyDescription("있으면 더 좋은 보조 요소 0~2개 (기준표 SUPPORTING 중 빠진 것). 감점 사유가 아니다. 없으면 빈 배열")
            List<String> optionalImprovements,
            @JsonPropertyDescription("면접관이 의심하거나 검증하고 싶어질 지점: 근거 없는 수치, '우리'만 있고 본인 역할이 없는 부분, 앞 답변과의 모순 등. 없으면 빈 배열")
            List<String> doubts,
            @JsonPropertyDescription("다시 답할 때의 방향: 어떤 순서로 무엇을 넣어 말하면 좋은지 2~4문장")
            String improvedDirection,
            @JsonPropertyDescription("추천 답변 (구어체 존댓말). 기준표의 핵심 요소를 지원자의 실제 경험으로 충족하도록 쓴다. 자기소개·지원 동기는 3~5문장, 경험 질문은 4~7문장. "
                    + "지원자 답변·배경·앞선 대화에 있는 사실만 쓰고, 없는 경험·수치·성과를 만들지 않는다. 핵심 요소에 필요한 사실이 없으면 빈칸을 넣지 말고 missingInfoQuestions 로 묻는다. "
                    + "지금 답변이 이미 핵심을 모두 충족해 고칠 것이 없으면 빈 문자열")
            String improvedAnswerExample,
            @JsonPropertyDescription("추천 답변을 그대로 답했을 때 같은 기준표로 스스로 예상한 점수 0~100 (추천 답변이 없으면 지금 답변 점수). 지금 답변보다 높지 않으면 추천 답변을 고쳐 다시 채점한다")
            int exampleExpectedScore,
            @JsonPropertyDescription("추천 답변을 완성하려면 지원자에게 더 들어야 하는 사실 0~3개 (질문 형태). 지어내지 않고 묻는다")
            List<String> missingInfoQuestions,
            @JsonPropertyDescription("다시 답한 경우 이전 답변보다 나아진 점과 여전히 부족한 점. 첫 답변이면 빈 문자열")
            String comparisonWithPrevious,
            @JsonPropertyDescription("이 질문의 의도를 지원자에게 설명하는 한 문장 (평가 공개 후에 보여 준다)")
            String questionIntentExplained,
            @JsonPropertyDescription("이 주제(본 질문과 그 꼬리 질문들)의 검증 장부. 꼬리 질문이 필요한지는 여기서 먼저 판단하고 next 를 정한다")
            AnswerEvaluationOutput.Verification verification,
            @JsonPropertyDescription("면접 전체의 평가 지도. 이전 지도(evaluation_map)를 이어받아 이번 답변으로 바뀐 영역만 고친다. 면접을 끝낼 수 있는지 여기서 판단한다")
            AnswerEvaluationOutput.InterviewAssessment assessment,
            @JsonPropertyDescription("다음 진행 제안. verification·assessment 의 판단과 어긋나면 안 된다")
            AnswerEvaluationOutput.NextStep next
    ) {
        AnswerEvaluationOutput toOutput() {
            AnswerEvaluationOutput.Rubric fullRubric = rubric == null ? null : rubric.toOutput();
            return new AnswerEvaluationOutput(fullRubric, score, summary, competencyScores, strengths, improvements, optionalImprovements, doubts,
                    improvedDirection, improvedAnswerExample,
                    new AnswerEvaluationOutput.ExampleSelfCheck(exampleExpectedScore, List.of(), missingInfoQuestions, ""),
                    comparisonWithPrevious, questionIntentExplained, verification, assessment, next);
        }
    }

    record Rubric(
            @JsonPropertyDescription("이 질문의 핵심 의도 한 문장 (면접관이 이 질문으로 무엇을 판단하려는가)") String questionFocus,
            @JsonPropertyDescription("기준표 요소: CORE(없으면 질문에 답했다고 볼 수 없는 것) 2~4개, 이어서 SUPPORTING(있으면 설득력이 오르지만 없어도 충분한 것) 0~3개. "
                    + "질문 가이드의 기대 요소를 기준으로, 질문마다 다르게") List<Criterion> criteria,
            @JsonPropertyDescription("이 답변만으로는 확인할 수 없어 별도 질문으로 확인할 것 (예: 짧은 근속 이력의 이유). 감점하지 않고 미검증으로 둔다") List<String> verifyLater
    ) {
        AnswerEvaluationOutput.Rubric toOutput() {
            List<AnswerEvaluationOutput.Criterion> core = new ArrayList<>();
            List<AnswerEvaluationOutput.Criterion> supporting = new ArrayList<>();
            for (Criterion criterion : criteria == null ? List.<Criterion>of() : criteria) {
                if (criterion == null) {
                    continue;
                }
                boolean isCore = TIER_CORE.equalsIgnoreCase(criterion.tier() == null ? "" : criterion.tier().strip());
                List<AnswerEvaluationOutput.Criterion> target = isCore ? core : supporting;
                String id = (isCore ? "core_" : "supporting_") + (target.size() + 1); // 순서로 붙이는 id: 다시 답할 때도 같은 순서로 이어 쓴다
                target.add(new AnswerEvaluationOutput.Criterion(id, criterion.description(), criterion.status(), criterion.evidence()));
            }
            return new AnswerEvaluationOutput.Rubric(questionFocus, core, supporting, List.of(), verifyLater);
        }
    }

    record Criterion(
            @JsonPropertyDescription("CORE 또는 SUPPORTING") String tier,
            @JsonPropertyDescription("무엇을 보여 줘야 하는지 한 문장") String description,
            @JsonPropertyDescription("MET(근거와 함께 충족) / PARTIAL(언급했지만 근거·본인 역할이 약함) / MISSING(없음) / UNVERIFIABLE(답변으로 판단 불가)") String status,
            @JsonPropertyDescription("판단 근거: 답변의 어떤 말 때문인지 (MISSING 이면 빈 문자열)") String evidence
    ) {
    }

    /** 기준표 없이 평가하던 이전 형식. 작은 스키마마저 거절될 때만 쓴다 */
    record Legacy(
            @JsonPropertyDescription("이 답변 전체 점수 0~100. 질문의 핵심 의도에 답했는지로 정한다 (점수 구간은 지침의 calibration 표)")
            int score,
            @JsonPropertyDescription("임원 면접관 입장의 한두 문장 총평 (존댓말)")
            String summary,
            @JsonPropertyDescription("이 답변에서 판단할 근거가 있는 역량만 평가. 근거를 먼저 쓰고 1~5점")
            List<AnswerEvaluationOutput.CompetencyScore> competencyScores,
            @JsonPropertyDescription("좋았던 점 1~3개. 답변의 어느 말이 왜 좋았는지 구체적으로")
            List<String> strengths,
            @JsonPropertyDescription("고쳐야 할 점 0~3개: 질문의 핵심이 빠졌거나 실제 문제(과장, 역할 불분명, 부정확한 회사 정보, 핵심 회피)가 있을 때만. 없으면 빈 배열")
            List<String> improvements,
            @JsonPropertyDescription("면접관이 의심하거나 검증하고 싶어질 지점. 없으면 빈 배열")
            List<String> doubts,
            @JsonPropertyDescription("다시 답할 때의 방향: 어떤 순서로 무엇을 넣어 말하면 좋은지 2~4문장")
            String improvedDirection,
            @JsonPropertyDescription("추천 답변 (구어체 존댓말). 지원자 답변·배경·앞선 대화에 있는 사실만 쓰고, 없는 경험·수치·성과를 만들지 않는다. 고칠 것이 없으면 빈 문자열")
            String improvedAnswerExample,
            @JsonPropertyDescription("다시 답한 경우 이전 답변보다 나아진 점과 여전히 부족한 점. 첫 답변이면 빈 문자열")
            String comparisonWithPrevious,
            @JsonPropertyDescription("이 질문의 의도를 지원자에게 설명하는 한 문장")
            String questionIntentExplained,
            @JsonPropertyDescription("이 주제의 검증 장부. 꼬리 질문이 필요한지는 여기서 먼저 판단하고 next 를 정한다")
            AnswerEvaluationOutput.Verification verification,
            @JsonPropertyDescription("면접 전체의 평가 지도. 이전 지도를 이어받아 이번 답변으로 바뀐 영역만 고친다")
            AnswerEvaluationOutput.InterviewAssessment assessment,
            @JsonPropertyDescription("다음 진행 제안. verification·assessment 의 판단과 어긋나면 안 된다")
            AnswerEvaluationOutput.NextStep next
    ) {
        AnswerEvaluationOutput toOutput() {
            return new AnswerEvaluationOutput(null, score, summary, competencyScores, strengths, improvements, List.of(), doubts,
                    improvedDirection, improvedAnswerExample, null, comparisonWithPrevious, questionIntentExplained, verification, assessment, next);
        }
    }
}
