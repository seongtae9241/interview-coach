package com.interviewcoach.domain.company.application;

import com.interviewcoach.domain.company.dto.CompanyResearchProgress;
import com.interviewcoach.domain.company.infrastructure.ClaudeCompanyResearchClient;
import com.interviewcoach.domain.company.infrastructure.ResearchProgressListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 조사 중인 회사 분석의 진행 상황을 메모리에 들고 있다가 화면 조회(폴링) 때 보여 준다.
 *
 * <p>진행 상황은 조사가 끝나면 필요 없어지는 임시 정보라 DB 에 쓰지 않는다 (몇 초마다 쓰기를 하지 않으려는 것도 있다).
 * 서버가 한 대(Render 무료)라 메모리로 충분하다. 서버가 다시 시작되면 사라지지만, 그때는 조사도 함께 끊겨
 * CompanyResearch.isStale 로 실패 처리된다.
 */
@Component
public class CompanyResearchProgressTracker {

    static final int TOTAL_STEPS = 3;
    static final int MAX_SEARCHES = ClaudeCompanyResearchClient.MAX_WEB_SEARCHES;
    private static final int MAX_ACTIVITIES = 12;
    private static final int MAX_TEXT_LENGTH = 80;

    private final Map<Long, ProgressState> progressByResearchId = new ConcurrentHashMap<>();
    private final Clock applicationClock;

    public CompanyResearchProgressTracker(Clock applicationClock) {
        this.applicationClock = applicationClock;
    }

    /** 조사를 접수했을 때: 1단계(준비)로 기록을 만들고, 이 조사 전용 리스너를 돌려준다 */
    public ResearchProgressListener start(Long researchId) {
        ProgressState state = new ProgressState();
        state.moveTo(1, "조사 준비 중", "AI 에게 조사를 요청했어요", now());
        progressByResearchId.put(researchId, state);
        return new TrackingListener(state);
    }

    /** 조사가 끝나면(성공·실패 모두) 지운다 */
    public void finish(Long researchId) {
        progressByResearchId.remove(researchId);
    }

    public Optional<CompanyResearchProgress> find(Long researchId) {
        return Optional.ofNullable(progressByResearchId.get(researchId)).map(ProgressState::snapshot);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(applicationClock);
    }

    /** 한 조사의 진행 상태. 백그라운드 스레드가 쓰고 요청 스레드가 읽으므로 모든 접근을 이 객체로 동기화한다 */
    private static final class ProgressState {
        private int step;
        private String stepLabel;
        private String currentAction;
        private int searchCount;
        private int pageReadCount;
        private int summaryChars;
        private String lastQuery;
        private final Deque<CompanyResearchProgress.Activity> activities = new ArrayDeque<>();

        synchronized void moveTo(int newStep, String newStepLabel, String action, LocalDateTime at) {
            step = newStep;
            stepLabel = newStepLabel;
            record(action, at);
        }

        synchronized void record(String action, LocalDateTime at) {
            currentAction = action;
            activities.addLast(new CompanyResearchProgress.Activity(at, action));
            while (activities.size() > MAX_ACTIVITIES) {
                activities.removeFirst();
            }
        }

        synchronized CompanyResearchProgress snapshot() {
            return new CompanyResearchProgress(step, TOTAL_STEPS, stepLabel, currentAction, searchCount, MAX_SEARCHES,
                    pageReadCount, summaryChars, List.copyOf(activities));
        }
    }

    /** 클라이언트가 알려 주는 실제 사건을 사람이 읽는 문장으로 바꿔 기록한다 */
    private final class TrackingListener implements ResearchProgressListener {
        private final ProgressState state;

        private TrackingListener(ProgressState state) {
            this.state = state;
        }

        @Override
        public void researchStarted() {
            state.moveTo(2, "웹에서 회사 정보 찾는 중", "AI 가 조사를 시작했어요", now());
        }

        @Override
        public void searching(String query) {
            synchronized (state) {
                state.searchCount++;
                state.lastQuery = shorten(query);
                state.record(query.isBlank() ? "웹 검색 중" : "'" + state.lastQuery + "' 검색 중", now());
            }
        }

        @Override
        public void searchFinished(int resultCount) {
            synchronized (state) {
                String target = state.lastQuery == null ? "검색" : "'" + state.lastQuery + "'";
                state.record(resultCount > 0 ? target + " 결과 " + resultCount + "건 확인" : target + " 결과 없음 — 다른 검색어로 찾아요", now());
            }
        }

        @Override
        public void readingPage(String url) {
            state.record(url.isBlank() ? "페이지 읽는 중" : "페이지 읽는 중: " + shorten(hostOf(url)), now());
        }

        @Override
        public void pageRead(String title) {
            synchronized (state) {
                state.pageReadCount++;
                state.record("페이지 읽음: " + shorten(title), now());
            }
        }

        @Override
        public void writingNotes() {
            state.record("찾은 자료를 읽고 조사 메모를 쓰는 중", now());
        }

        @Override
        public void summarizing() {
            state.moveTo(3, "면접 준비 자료로 정리 중", "회사 정보·예상 질문·준비할 분야를 정리하기 시작했어요", now());
        }

        @Override
        public void summaryProgress(int writtenChars) {
            synchronized (state) {
                state.summaryChars = writtenChars; // 글자 하나하나를 기록에 남기지는 않는다 (숫자만 갱신)
            }
        }
    }

    private static String shorten(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.strip().replaceAll("\\s+", " ");
        return oneLine.length() <= MAX_TEXT_LENGTH ? oneLine : oneLine.substring(0, MAX_TEXT_LENGTH) + "…";
    }

    /** 긴 주소 대신 사이트 이름만 보여 준다 (쿼리 문자열에 든 값이 화면에 나가지 않게) */
    private static String hostOf(String url) {
        try {
            String host = java.net.URI.create(url).getHost();
            return host == null ? "" : host;
        } catch (IllegalArgumentException brokenUrl) {
            return "";
        }
    }
}
