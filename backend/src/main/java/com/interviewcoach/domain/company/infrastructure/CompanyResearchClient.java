package com.interviewcoach.domain.company.infrastructure;

import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;

import java.util.List;

/** 회사를 웹에서 조사하고 면접 준비 자료로 정리하는 AI 클라이언트 (키가 없으면 빈이 없다) */
public interface CompanyResearchClient {

    /**
     * @param usageMeter       응답마다 토큰·검색 횟수를 더하고, 남은 예산을 넘으면 조사를 멈춘다
     * @param progressListener 검색·페이지 읽기·정리 같은 실제 진행 상황을 그때그때 알린다 (화면의 로딩 안내용)
     */
    CompanyResearchResult research(CompanyResearchInput researchInput, AiUsageMeter usageMeter, ResearchProgressListener progressListener);

    String modelName();

    record CompanyResearchResult(CompanyResearchOutput output, List<ResearchSource> sources) {
    }
}
