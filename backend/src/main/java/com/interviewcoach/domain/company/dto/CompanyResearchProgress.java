package com.interviewcoach.domain.company.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 조사 중인 회사 분석의 현재 진행 상황 (화면의 로딩 안내용).
 *
 * @param step          지금 단계 번호 1~totalSteps
 * @param totalSteps    전체 단계 수
 * @param stepLabel     지금 단계 이름 (예: "웹에서 회사 정보 찾는 중")
 * @param currentAction 바로 지금 하고 있는 일 (예: "'케이사인 채용' 검색 결과 8건 확인")
 * @param searchCount   지금까지 한 웹 검색 횟수
 * @param maxSearches   웹 검색 최대 횟수 (이만큼 하면 조사를 마무리한다)
 * @param pageReadCount 직접 열어 읽은 페이지 수
 * @param summaryChars  정리 단계에서 지금까지 받은 글자 수
 * @param activities    최근 진행 기록 (오래된 것 → 최신 순, 최대 12개)
 */
public record CompanyResearchProgress(
        int step,
        int totalSteps,
        String stepLabel,
        String currentAction,
        int searchCount,
        int maxSearches,
        int pageReadCount,
        int summaryChars,
        List<Activity> activities
) {
    public record Activity(LocalDateTime at, String text) {
    }
}
