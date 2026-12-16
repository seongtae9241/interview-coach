package com.interviewcoach.domain.company.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 회사 분석 결과의 모양 (2단계 정리 요청의 구조화 출력).
 * 1단계 웹 조사 메모에 있는 사실만 옮기고, 확인 못 한 항목은 비워 두거나 cautions 에 적게 한다.
 */
public record CompanyResearchOutput(
        @JsonPropertyDescription("조사한 회사의 정식 이름 (예: (주)에이텐시스템)")
        String companyName,
        @JsonPropertyDescription("회사를 한 문장으로 소개")
        String oneLineSummary,
        @JsonPropertyDescription("회사 기본 정보. 설립, 대표, 직원 수, 매출, 본사 위치, 근무 형태 등 확인된 것만. label 은 짧게")
        List<Fact> companyFacts,
        @JsonPropertyDescription("주요 제품·서비스와 하는 일. 면접 전에 꼭 이해하고 갈 것 위주")
        List<Product> products,
        @JsonPropertyDescription("최근 1년 안의 소식 (수상, 투자, 제휴 등). 날짜를 앞에 붙인다")
        List<String> recentNews,
        @JsonPropertyDescription("채용 공고의 담당 업무. 공고를 찾지 못했으면 빈 배열")
        List<String> jobDuties,
        @JsonPropertyDescription("자격 요건 (필수)")
        List<String> requirements,
        @JsonPropertyDescription("우대 사항")
        List<String> preferred,
        @JsonPropertyDescription("공고나 자료에서 확인한 기술 스택")
        List<String> techStack,
        @JsonPropertyDescription("채용 절차 (예: 서류 → 1차 면접 → 2차 면접)")
        List<String> hiringProcess,
        @JsonPropertyDescription("공개된 면접 후기·기업 리뷰 요약. 볼 수 없었으면 그렇다고 쓴다")
        String interviewReviewSummary,
        @JsonPropertyDescription("이 회사 기술 면접을 위해 준비할 분야. 우선순위 높은 순으로 3~6개")
        List<CategoryRecommendation> recommendedCategories,
        @JsonPropertyDescription("이 회사에서 나올 만한 예상 질문 8~15개. 기본·지원동기, 기술, 회사 제품 상황 질문을 섞는다")
        List<ExpectedQuestion> expectedQuestions,
        @JsonPropertyDescription("회사 요구사항과 지원자 경험 연결. 지원자가 쓴 경험만 근거로 하고, 경험 입력이 없으면 빈 배열")
        List<ExperienceMatch> experienceMatches,
        @JsonPropertyDescription("회사 요구에 비해 지원자가 부족해 보여 미리 대응을 준비할 점. 경험 입력이 없으면 공고 기준 일반적인 준비 포인트")
        List<String> weakPointsToPrepare,
        @JsonPropertyDescription("면접 마지막에 지원자가 물어볼 만한 질문 4~6개")
        List<String> questionsToAsk,
        @JsonPropertyDescription("주의할 점: 같은 이름의 다른 회사가 있는지, 확인하지 못한 정보, 오래된 정보 등")
        List<String> cautions
) {
    public record Fact(
            @JsonPropertyDescription("항목 이름 (예: 설립, 직원 수)") String label,
            @JsonPropertyDescription("내용") String value
    ) {
    }

    public record Product(
            @JsonPropertyDescription("제품·서비스 이름") String name,
            @JsonPropertyDescription("무엇을 하는지, 주요 기능") String description
    ) {
    }

    public record CategoryRecommendation(
            @JsonPropertyDescription("분야 코드. 주어진 목록의 코드만 사용") String category,
            @JsonPropertyDescription("우선순위 1(가장 중요)~3") int priority,
            @JsonPropertyDescription("이 회사에서 이 분야가 중요한 이유 (공고·제품 근거)") String reason,
            @JsonPropertyDescription("이 분야 안에서 특히 볼 주제 2~5개") List<String> focusTopics
    ) {
    }

    public record ExpectedQuestion(
            @JsonPropertyDescription("면접관 말투의 질문") String question,
            @JsonPropertyDescription("이 질문으로 확인하려는 것") String intent,
            @JsonPropertyDescription("답변 포인트") String answerTip
    ) {
    }

    public record ExperienceMatch(
            @JsonPropertyDescription("회사가 원하는 것") String requirement,
            @JsonPropertyDescription("지원자가 쓴 경험 중 연결되는 것 (지어내지 않는다)") String myExperience,
            @JsonPropertyDescription("면접에서 어떻게 말하면 좋은지") String howToPresent
    ) {
    }
}
