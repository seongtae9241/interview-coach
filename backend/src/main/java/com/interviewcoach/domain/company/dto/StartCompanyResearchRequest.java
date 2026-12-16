package com.interviewcoach.domain.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 회사 분석 요청. 회사 이름만 필수이고, 나머지는 넣을수록 결과가 정확해진다.
 *
 * @param companyName  회사 이름
 * @param positionName 지원 직무 (예: 백엔드 개발, 프론트엔드)
 * @param jobPosting   채용 공고 본문 붙여넣기 (같은 이름 회사 구분·요건 파악에 쓴다)
 * @param myExperience 내 경력·프로젝트 요약 (회사 요구와 내 경험을 연결해 준다)
 */
public record StartCompanyResearchRequest(
        @NotBlank(message = "회사 이름을 입력해 주세요.")
        @Size(max = 60, message = "회사 이름은 60자 이내로 입력해 주세요.")
        String companyName,
        @Size(max = 60, message = "지원 직무는 60자 이내로 입력해 주세요.")
        String positionName,
        @Size(max = 8000, message = "채용 공고는 8,000자 이내로 붙여 넣어 주세요.")
        String jobPosting,
        @Size(max = 4000, message = "내 경험은 4,000자 이내로 입력해 주세요.")
        String myExperience
) {
}
