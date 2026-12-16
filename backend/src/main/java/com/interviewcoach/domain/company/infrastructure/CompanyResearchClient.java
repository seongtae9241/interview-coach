package com.interviewcoach.domain.company.infrastructure;

import java.util.List;

/** 회사를 웹에서 조사하고 면접 준비 자료로 정리하는 AI 클라이언트 (키가 없으면 빈이 없다) */
public interface CompanyResearchClient {

    CompanyResearchResult research(CompanyResearchInput researchInput);

    String modelName();

    record CompanyResearchResult(CompanyResearchOutput output, List<ResearchSource> sources) {
    }
}
