package com.interviewcoach.domain.company.infrastructure;

import java.util.List;

/**
 * 회사 분석에 필요한 입력.
 *
 * @param companyName      회사 이름 (필수)
 * @param positionName     지원 직무 (선택, 예: 백엔드 개발)
 * @param jobPosting       사용자가 붙여 넣은 채용 공고 (선택)
 * @param myExperience     사용자가 쓴 내 경험 요약 (선택)
 * @param categoryCatalog  추천에 쓸 수 있는 분야 목록 ("JAVA: Java" 형태)
 * @param today            오늘 날짜 (최근 소식 기준)
 */
public record CompanyResearchInput(String companyName, String positionName, String jobPosting, String myExperience,
                                   List<String> categoryCatalog, String today) {
}
