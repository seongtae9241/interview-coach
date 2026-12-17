package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 답변 하나에 대한 임원 면접관의 평가 (구조화 출력 스키마).
 * 점수는 프레임워크의 1·3·5점 기준(anchor)에 맞춰 역량별로 매기고, 근거(evidence)를 점수보다 먼저 쓰게 한다.
 */
public record AnswerEvaluationOutput(
        @JsonPropertyDescription("먼저 이 질문의 채점 기준표를 정하고 답변을 비춘다. 점수·고칠 점·답변 예시는 모두 이 기준표에서 나와야 한다")
        Rubric rubric,
        @JsonPropertyDescription("이 답변 전체 점수 0~100. 기준표의 핵심 요소 충족도로 정한다 (점수 구간은 지침의 calibration 표). 역량별 점수와 어긋나지 않게")
        int score,
        @JsonPropertyDescription("임원 면접관 입장의 한두 문장 총평 (존댓말)")
        String summary,
        @JsonPropertyDescription("이 답변에서 판단할 근거가 있는 역량만 평가. 근거를 먼저 쓰고 1~5점. 이 답변으로 판단할 수 없는 역량은 넣지 않는다(낮은 점수로 대신하지 않는다)")
        List<CompetencyScore> competencyScores,
        @JsonPropertyDescription("좋았던 점 1~3개. 답변의 어느 말이 왜 좋았는지 구체적으로")
        List<String> strengths,
        @JsonPropertyDescription("고쳐야 할 점 0~3개: 기준표의 핵심 요소가 빠졌거나(MISSING·PARTIAL) 답변에 실제 문제(과장, 역할 불분명, 부정확한 회사 정보, 핵심 회피)가 있을 때만. 핵심을 다 갖췄으면 빈 배열. 감점 사유와 1:1 로 대응")
        List<String> improvements,
        @JsonPropertyDescription("있으면 더 좋은 보조 요소 0~2개 (기준표 supporting 중 빠진 것). 감점 사유가 아니다. 없으면 빈 배열")
        List<String> optionalImprovements,
        @JsonPropertyDescription("면접관이 의심하거나 검증하고 싶어질 지점: 근거 없는 수치, '우리'만 있고 본인 역할이 없는 부분, 앞 답변과의 모순 등. 없으면 빈 배열")
        List<String> doubts,
        @JsonPropertyDescription("다시 답할 때의 방향: 어떤 순서로 무엇을 넣어 말하면 좋은지 2~4문장")
        String improvedDirection,
        @JsonPropertyDescription("추천 답변 (구어체 존댓말). 기준표의 핵심 요소를 지원자의 실제 경험으로 충족하도록 쓴다. 자기소개·지원 동기는 3~5문장, 경험 질문은 4~7문장. "
                + "지원자 답변·배경·앞선 대화에 있는 사실만 쓰고, 없는 경험·수치·성과를 만들지 않는다. 핵심 요소에 필요한 사실이 없으면 빈칸을 넣지 말고 missingInfoQuestions 로 묻는다. "
                + "지금 답변이 이미 핵심을 모두 충족해 고칠 것이 없으면 빈 문자열")
        String improvedAnswerExample,
        @JsonPropertyDescription("추천 답변을 내놓기 전에 같은 기준표로 스스로 채점한 결과. 예상 점수가 지금 답변보다 높지 않으면 추천 답변을 고쳐 다시 채점한다")
        ExampleSelfCheck exampleCheck,
        @JsonPropertyDescription("다시 답한 경우 이전 답변보다 나아진 점과 여전히 부족한 점. 첫 답변이면 빈 문자열")
        String comparisonWithPrevious,
        @JsonPropertyDescription("이 질문의 의도를 지원자에게 설명하는 한 문장 (평가 공개 후에 보여 준다)")
        String questionIntentExplained,
        @JsonPropertyDescription("이 주제(본 질문과 그 꼬리 질문들)의 검증 장부. 꼬리 질문이 필요한지는 여기서 먼저 판단하고 next 를 정한다")
        Verification verification,
        @JsonPropertyDescription("면접 전체의 평가 지도. 이전 지도(evaluation_map)를 이어받아 이번 답변으로 바뀐 영역만 고친다. 면접을 끝낼 수 있는지 여기서 판단한다")
        InterviewAssessment assessment,
        @JsonPropertyDescription("다음 진행 제안. verification·assessment 의 판단과 어긋나면 안 된다")
        NextStep next
) {
    /**
     * 질문별 채점 기준표. 같은 질문을 다시 답할 때는 처음 정한 기준표를 그대로 쓴다 (기준을 매번 바꾸지 않게).
     */
    public record Rubric(
            @JsonPropertyDescription("이 질문의 핵심 의도 한 문장 (면접관이 이 질문으로 무엇을 판단하려는가)") String questionFocus,
            @JsonPropertyDescription("핵심 요소 2~4개: 이것이 없으면 질문에 답했다고 볼 수 없는 것. 질문 가이드의 기대 요소를 기준으로, 질문마다 다르게") List<Criterion> core,
            @JsonPropertyDescription("보조 요소 0~3개: 있으면 설득력이 올라가지만 없어도 핵심 답변으로 충분한 것") List<Criterion> supporting,
            @JsonPropertyDescription("이 질문에서는 굳이 말할 필요가 없는 것 (예: 지원 동기 질문의 기술 구현 상세). 이것이 없다고 감점하지 않는다") List<String> notNeeded,
            @JsonPropertyDescription("이 답변만으로는 확인할 수 없어 별도 질문·꼬리 질문으로 확인할 것 (예: 짧은 근속 이력의 이유, 장기 근속 의지의 근거). 감점하지 않고 미검증으로 둔다") List<String> verifyLater
    ) {
    }

    public record Criterion(
            @JsonPropertyDescription("짧은 영문 소문자 id (예: company_reason). 다시 답할 때 같은 id") String id,
            @JsonPropertyDescription("무엇을 보여 줘야 하는지 한 문장") String description,
            @JsonPropertyDescription("MET(근거와 함께 충족) / PARTIAL(언급했지만 근거·본인 역할이 약함) / MISSING(없음) / UNVERIFIABLE(답변으로 판단 불가)") String status,
            @JsonPropertyDescription("판단 근거: 답변의 어떤 말 때문인지 (MISSING 이면 빈 문자열)") String evidence
    ) {
    }

    public record ExampleSelfCheck(
            @JsonPropertyDescription("추천 답변을 그대로 답했을 때 같은 기준표로 예상한 점수 0~100. 추천 답변이 없으면 지금 답변 점수") int expectedScore,
            @JsonPropertyDescription("추천 답변에 쓴 사실과 출처 (예: '공동인증서 본인 확인 화면 개발 — 배경'). 출처는 답변 / 배경 / Q번호") List<String> factsUsed,
            @JsonPropertyDescription("추천 답변을 완성하려면 지원자에게 더 들어야 하는 사실 0~3개 (질문 형태). 지어내지 않고 묻는다") List<String> missingInfoQuestions,
            @JsonPropertyDescription("예상 점수의 이유 한 문장: 어떤 핵심 요소를 충족했고 무엇이 남는지") String reason
    ) {
    }

    public record CompetencyScore(
            @JsonPropertyDescription("역량 코드. 주어진 목록의 코드만") String code,
            @JsonPropertyDescription("이 점수를 준 근거: 답변의 어떤 말 때문인지 (한 문장)") String evidence,
            @JsonPropertyDescription("1~5 정수. 기준표의 1·3·5점 설명에 맞춰서") int score
    ) {
    }

    /**
     * 주제 하나의 검증 장부. 꼬리 질문을 할 때마다 이어 쓴다 (이전 장부는 입력의 topic_ledger 로 들어온다).
     * 서버는 이 장부로 "꼬리 질문이 정말 필요한가", "같은 의문을 몇 번째 묻는가"를 판단한다.
     */
    public record Verification(
            @JsonPropertyDescription("이 답변까지 들은 뒤의 상태 하나: SUFFICIENT(충분히 구체적·검증됨) / PARTIAL_EVIDENCE(일부 근거 부족) / ROLE_UNCLEAR(본인 역할 불분명) / "
                    + "CONTRADICTION(앞 답변과 실제 모순) / UNVERIFIED_CLAIM(중요한 주장이 검증 안 됨) / REPEATEDLY_INSUFFICIENT(같은 의문을 물었는데도 계속 불충분)") String answerState,
            @JsonPropertyDescription("이 답변으로 풀린 이전 의문들 (topic_ledger 의 openIssues 중). 꼬리 질문에 제대로 답했으면 반드시 VERIFIED 로 적는다. 첫 본 질문 답변이면 빈 배열") List<ResolvedIssue> resolvedIssues,
            @JsonPropertyDescription("아직 확인되지 않은 의문. 평가에 중요한 것만, 중요한 순서대로 0~4개. 이전 장부에서 아직 안 풀린 것은 같은 id 로 이어 쓴다. 충분히 확인됐으면 빈 배열") List<Issue> openIssues,
            @JsonPropertyDescription("이 주제 전체(본 질문 답변 + 지금까지의 꼬리 답변)를 듣고 내린 현재 결론. 역량별 1~5점. 꼬리 답변으로 입증된 것은 올리고, 그럴듯했지만 근거를 못 댄 것은 내린다") List<TopicCompetency> topicAssessment,
            @JsonPropertyDescription("꼬리 질문이 필요한 이유 또는 필요 없는 이유 한 문장. '평가에 무엇이 빠져 있는가' 관점으로") String followUpNecessity
    ) {
    }

    public record Issue(
            @JsonPropertyDescription("짧은 영문 소문자 id (예: metric_baseline, own_role, blame). 이전 장부의 의문을 이어 쓸 때는 같은 id") String id,
            @JsonPropertyDescription("검증 단계: FACT(핵심 사실) / ROLE(구체적 행동·본인 역할) / DECISION(판단 근거·의사결정) / RESULT(결과·객관적 성과) / "
                    + "RESPONSIBILITY(책임 인정·배운 점) / REPRODUCIBILITY(비슷한 상황에서 재현) / CONSISTENCY(앞 답변과의 일치) / MOTIVATION(회사를 택한 이유)") String stage,
            @JsonPropertyDescription("HIGH(이게 확인 안 되면 이 답변의 핵심 주장을 믿을 수 없음) / MEDIUM(평가가 달라질 수 있음) / LOW(있으면 좋지만 평가에 큰 영향 없음)") String importance,
            @JsonPropertyDescription("무엇이 확인되지 않았는지 한 문장. 지원자가 한 말을 인용해서") String description
    ) {
    }

    public record ResolvedIssue(
            @JsonPropertyDescription("풀린 의문의 id (topic_ledger 의 id 그대로)") String id,
            @JsonPropertyDescription("VERIFIED(구체적으로 입증) / PARTIAL(일부만 설명) / ADMITTED(모른다·측정 안 했다고 솔직히 인정) / CONTRADICTED(설명이 앞 답변과 충돌)") String outcome,
            @JsonPropertyDescription("확인된 내용 한 문장 (지원자가 한 말 기준)") String note
    ) {
    }

    public record TopicCompetency(
            @JsonPropertyDescription("역량 코드") String code,
            @JsonPropertyDescription("이 주제 전체를 보고 이 점수를 준 근거 한 문장") String basis,
            @JsonPropertyDescription("1~5 정수") int score
    ) {
    }

    /** 면접 전체에서 평가 영역마다 근거가 충분한지. 면접 종료는 질문 개수가 아니라 이 지도로 정한다 */
    public record InterviewAssessment(
            @JsonPropertyDescription("평가 영역 전부(주어진 목록의 코드 하나씩)의 현재 상태") List<AreaStatus> areas,
            @JsonPropertyDescription("지금 면접을 끝내도 채용 적합성을 판단할 수 있으면 true. 조건: 주요 영역의 근거 확보, 핵심 강점과 부족한 점 구분 가능, "
                    + "중요한 경험·성과의 신뢰성 확인, 평가를 바꿀 만한 모순·미확인 사항이 남지 않음 (계속 회피·반복해서 확인할 수 없는 것은 UNVERIFIABLE 로 두고 끝낼 수 있다)") boolean readyToConclude,
            @JsonPropertyDescription("끝낼 수 있는 이유, 또는 아직 끝낼 수 없는 이유(무엇이 빠졌는지) 한두 문장") String conclusionReason
    ) {
    }

    public record AreaStatus(
            @JsonPropertyDescription("평가 영역 코드") String area,
            @JsonPropertyDescription("VERIFIED(판단 근거 충분) / PARTIAL(근거 일부) / NOT_YET(아직 근거 없음) / UNVERIFIABLE(물었지만 회피·반복으로 확인 불가)") String status,
            @JsonPropertyDescription("현재까지의 평가 1~5. NOT_YET 이면 0") int score,
            @JsonPropertyDescription("근거 한 문장 (어느 질문의 어떤 말인지 Q번호로). NOT_YET 이면 빈 문자열") String basis
    ) {
    }

    public record NextStep(
            @JsonPropertyDescription("FOLLOW_UP(같은 주제 꼬리 질문) / NEXT_MAIN(아직 근거가 부족한 영역의 새 본 질문) / END(assessment.readyToConclude 가 true 일 때만) 중 하나") String action,
            @JsonPropertyDescription("FOLLOW_UP 이면 적용한 꼬리 질문 규칙 ID, 아니면 빈 문자열") String ruleId,
            @JsonPropertyDescription("FOLLOW_UP 이면 이 질문으로 확인할 openIssues 의 id (가장 중요한 것 하나), 아니면 빈 문자열") String targetIssueId,
            @JsonPropertyDescription("NEXT_MAIN 이면 고른 후보 질문 ID, 아니면 빈 문자열") String questionId,
            @JsonPropertyDescription("NEXT_MAIN 이면 이 질문으로 확인하려는 평가 영역 코드 (아직 근거가 부족한 영역), 아니면 빈 문자열") String targetArea,
            @JsonPropertyDescription("면접관이 실제로 할 말 (구어체 존댓말 한두 문장). FOLLOW_UP 이면 방금 답변의 구체적인 말을 짚어서 묻는다. NEXT_MAIN 이면 후보 질문을 자연스럽게 다듬은 문장. END 면 빈 문자열") String question,
            @JsonPropertyDescription("이 질문으로 확인하려는 것 (지원자에게는 나중에 공개)") String intent,
            @JsonPropertyDescription("이 질문이 보는 역량 코드 1~3개") List<String> competencies
    ) {
    }
}
