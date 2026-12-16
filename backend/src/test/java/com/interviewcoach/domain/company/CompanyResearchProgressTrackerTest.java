package com.interviewcoach.domain.company;

import com.interviewcoach.domain.company.application.CompanyResearchProgressTracker;
import com.interviewcoach.domain.company.dto.CompanyResearchProgress;
import com.interviewcoach.domain.company.infrastructure.ResearchProgressListener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/** 회사 분석 진행 상황: 실제 사건(검색·페이지 읽기·정리)이 단계와 안내 문장으로 바뀌는지 확인한다 */
class CompanyResearchProgressTrackerTest {

    private final CompanyResearchProgressTracker tracker =
            new CompanyResearchProgressTracker(Clock.fixed(Instant.parse("2026-12-16T01:00:00Z"), ZoneId.of("Asia/Seoul")));

    @Test
    @DisplayName("검색·페이지 읽기·정리 순서대로 단계와 횟수가 올라가고, 끝나면 지워진다")
    void tracksRealEvents() {
        ResearchProgressListener listener = tracker.start(1L);
        assertThat(tracker.find(1L)).get().extracting(CompanyResearchProgress::step).isEqualTo(1);

        listener.researchStarted();
        listener.searching("케이사인 채용");
        listener.searchFinished(8);
        listener.readingPage("https://www.example.com/careers?token=secret");
        listener.pageRead("채용 안내");
        listener.writingNotes();

        CompanyResearchProgress researching = tracker.find(1L).orElseThrow();
        assertThat(researching.step()).isEqualTo(2);
        assertThat(researching.searchCount()).isEqualTo(1);
        assertThat(researching.pageReadCount()).isEqualTo(1);
        assertThat(researching.activities()).extracting(CompanyResearchProgress.Activity::text)
                .contains("'케이사인 채용' 결과 8건 확인", "페이지 읽는 중: www.example.com")
                .noneMatch(text -> text.contains("secret")); // 주소의 쿼리 문자열은 화면에 내보내지 않는다

        listener.summarizing();
        listener.summaryProgress(1500);
        CompanyResearchProgress summarizing = tracker.find(1L).orElseThrow();
        assertThat(summarizing.step()).isEqualTo(3);
        assertThat(summarizing.summaryChars()).isEqualTo(1500);

        tracker.finish(1L);
        assertThat(tracker.find(1L)).isEmpty();
    }
}
