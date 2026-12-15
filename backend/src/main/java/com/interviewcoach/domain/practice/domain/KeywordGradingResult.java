package com.interviewcoach.domain.practice.domain;

import java.util.List;

/**
 * 키워드 채점 결과.
 *
 * @param score           0~100
 * @param matchedKeywords 답변에 들어간 핵심 개념 (대표 표기)
 * @param missingKeywords 빠진 핵심 개념 (대표 표기) → 약점 분석에서 "자주 빠뜨리는 개념"으로 집계
 */
public record KeywordGradingResult(int score, List<String> matchedKeywords, List<String> missingKeywords) {
}
