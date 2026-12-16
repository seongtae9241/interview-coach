package com.interviewcoach.domain.company.infrastructure;

/**
 * 회사 분석이 실제로 어디까지 진행됐는지 알려 받는 통로.
 *
 * <p>AI 응답을 스트리밍으로 받으면서 "검색을 시작했다", "페이지를 읽었다" 같은 일이 실제로 일어난 순간에만 부른다.
 * 그래서 화면에 보이는 진행 상황은 꾸며 낸 애니메이션이 아니라 서버가 본 그대로다.
 * 구현은 여러 스레드(백그라운드 조사 · 화면의 조회 요청)에서 동시에 쓰이므로 스레드에 안전해야 한다.
 */
public interface ResearchProgressListener {

    /** 아무것도 하지 않는 리스너 (테스트·진행 상황이 필요 없을 때) */
    ResearchProgressListener NONE = new ResearchProgressListener() { };

    /** 1단계 시작: AI 가 웹 조사를 시작했다 */
    default void researchStarted() { }

    /** AI 가 이 검색어로 웹 검색을 했다 */
    default void searching(String query) { }

    /** 방금 한 검색이 결과 문서 resultCount 개를 돌려줬다 */
    default void searchFinished(int resultCount) { }

    /** AI 가 이 주소의 페이지를 열어 읽기 시작했다 */
    default void readingPage(String url) { }

    /** 페이지를 다 읽었다 (title: 페이지 제목) */
    default void pageRead(String title) { }

    /** AI 가 찾은 자료를 바탕으로 조사 메모를 쓰고 있다 */
    default void writingNotes() { }

    /** 2단계 시작: 조사 메모를 면접 준비 자료(회사 정보·예상 질문)로 정리한다 */
    default void summarizing() { }

    /** 정리 결과를 writtenChars 자까지 받았다 (정리 단계의 진행 정도) */
    default void summaryProgress(int writtenChars) { }
}
