package com.interviewcoach.domain.executive.knowledge;

import java.util.List;

/**
 * 회사별 면접 프로필 (executive/company_profiles.json).
 * 공식 자료에서 확인한 사실, 면접 후기로 보고된 내용, 그로부터 추론한 가설을 섞지 않고 따로 둔다.
 * 후기는 개인 경험이므로 "이 회사의 공식 면접 방식"으로 말하지 않는다.
 */
public record CompanyProfile(
        String company,
        List<String> aliases,
        List<ProfileFact> officialFacts,
        List<ProfileFact> reportedInterviewFacts,
        List<ProfileFact> hypotheses,
        List<String> expectedQuestions,
        String lastVerified
) {
    public record ProfileFact(String fact, List<String> sourceIds, String applicability) {
    }
}
