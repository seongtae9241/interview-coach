package com.interviewcoach.domain.company.infrastructure;

/** 조사에 쓰인 웹 문서 (검색 결과 인용·직접 읽은 페이지에서 모은다. 모델이 쓴 URL 이 아니라 API 응답에서 꺼낸 값) */
public record ResearchSource(String title, String url) {
}
