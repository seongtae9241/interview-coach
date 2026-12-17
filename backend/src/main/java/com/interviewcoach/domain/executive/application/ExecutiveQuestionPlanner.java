package com.interviewcoach.domain.executive.application;

import com.interviewcoach.domain.executive.domain.ExecutiveInterview;
import com.interviewcoach.domain.executive.domain.ExecutiveTurn;
import com.interviewcoach.domain.executive.domain.TurnKind;
import com.interviewcoach.domain.executive.infrastructure.CandidateQuestion;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import com.interviewcoach.domain.executive.knowledge.KnowledgeQuestion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 다음 본 질문 후보를 고른다. 질문 "주제"는 AI 가 아니라 서버가 정한다 → 면접이 한쪽으로 쏠리거나 엉뚱한 질문이 나오지 않는다.
 *
 * <p>본 질문 개수는 정해져 있지 않다. 면접관(AI)이 평가 지도에서 "아직 근거가 부족한 영역"을 보고 다음 주제를 고르고,
 * 근거가 충분하다고 판단하면 마무리 질문을 거쳐 끝낸다. 이 클래스는 그 후보를 준비한다.
 *
 * <p>규칙
 * <ul>
 *   <li>한 면접에서 같은 유형(지원 동기, 갈등 ...)은 한 번만</li>
 *   <li>면접 압박 강도보다 센 질문은 내지 않는다</li>
 *   <li>아직 근거가 부족한 평가 영역을 확인하기 좋은 유형에 큰 가산점</li>
 *   <li>그다음은 임원 면접에서 자주 나오는 흐름(지원 동기 → 성과 → 갈등·실패 → 가치관 → 장기 목표)</li>
 *   <li>지난 면접에서 약했던 역량을 보는 질문, 지원 회사에서 실제로 보고된 질문, 근거가 많은 질문에 가산점</li>
 *   <li>마무리 질문("마지막으로 하고 싶은 말")은 후보에 넣지 않고, 면접관이 끝내기로 했을 때 따로 낸다</li>
 *   <li>이직 사유 질문은 배경에 경력이 보일 때만</li>
 * </ul>
 * 같은 점수 안에서는 무작위로 섞어 매번 똑같은 면접이 되지 않게 한다.
 */
@Component
@RequiredArgsConstructor
public class ExecutiveQuestionPlanner {

    /** 기본 흐름. 앞에 있을수록 먼저 나온다 */
    private static final List<String> TYPE_FLOW = List.of(
            "MOTIVATION", "ACHIEVEMENT", "CONFLICT", "FAILURE_CRISIS", "RESPONSIBILITY_INITIATIVE", "VALUES_ETHICS",
            "TEAMWORK", "JOB_EXPERTISE", "COMPANY_INDUSTRY", "PRESSURE", "SELF_AWARENESS", "LONG_TERM_GOAL", "UNEXPECTED", "TURNOVER");
    private static final List<String> EXPERIENCED_HIRE_HINTS = List.of("경력", "재직", "이직", "퇴사", "근무 중", "년차");
    private static final int MAX_CANDIDATES = 4;
    private static final double GAP_AREA_BONUS = 10;

    private final ExecutiveKnowledgeBase knowledgeBase;

    /**
     * AI 에게 보여 줄 다음 본 질문 후보 (유형이 서로 다른 최대 4개). 낼 질문이 없으면 빈 목록.
     *
     * @param gapAreas 아직 근거가 부족한 평가 영역 코드 (모르면 빈 집합 → 기본 흐름대로)
     */
    public List<CandidateQuestion> candidates(ExecutiveInterview interview, List<ExecutiveTurn> turns, Set<String> gapAreas) {
        Set<String> gapTypes = knowledgeBase.evaluationAreas().stream()
                .filter(area -> gapAreas.contains(area.code()))
                .flatMap(area -> area.questionTypes() == null ? java.util.stream.Stream.<String>empty() : area.questionTypes().stream())
                .collect(Collectors.toSet());
        Map<String, ScoredQuestion> bestPerType = new LinkedHashMap<>(); // 유형마다 가장 점수가 높은 질문 하나씩
        for (KnowledgeQuestion question : pool(interview, turns, false)) {
            double score = priority(question, interview) + (gapTypes.contains(question.type()) ? GAP_AREA_BONUS : 0);
            ScoredQuestion scored = new ScoredQuestion(question, score);
            bestPerType.merge(question.type(), scored, (current, challenger) -> challenger.score() > current.score() ? challenger : current);
        }
        return bestPerType.values().stream()
                .sorted(Comparator.comparingDouble(ScoredQuestion::score).reversed())
                .limit(MAX_CANDIDATES)
                .map(scored -> toCandidate(scored.question()))
                .toList();
    }

    /** 면접을 마무리할 때 낼 질문 ("마지막으로 하고 싶은 말"). 이미 했거나 쓸 질문이 없으면 비어 있다 */
    public Optional<KnowledgeQuestion> closingQuestion(ExecutiveInterview interview, List<ExecutiveTurn> turns) {
        if (closingAsked(turns)) {
            return Optional.empty();
        }
        return pool(interview, turns, true).stream().max(Comparator.comparingDouble(question -> priority(question, interview)));
    }

    public boolean closingAsked(List<ExecutiveTurn> turns) {
        return turns.stream().anyMatch(turn -> turn.getKind() == TurnKind.MAIN && ExecutiveKnowledgeBase.CLOSING_TYPE.equals(turn.getQuestionType()));
    }

    /** AI 가 고른 질문 ID 가 지금 낼 수 있는 질문인지 확인하고, 아니면 서버 1순위 후보로 바꾼다 */
    public Optional<KnowledgeQuestion> resolveMainQuestion(String proposedQuestionId, ExecutiveInterview interview, List<ExecutiveTurn> turns,
                                                           Set<String> gapAreas) {
        List<CandidateQuestion> allowed = candidates(interview, turns, gapAreas);
        if (allowed.isEmpty()) {
            return Optional.empty();
        }
        Set<String> available = pool(interview, turns, false).stream().map(KnowledgeQuestion::id).collect(Collectors.toSet());
        return knowledgeBase.question(proposedQuestionId).filter(question -> available.contains(question.id()))
                .or(() -> knowledgeBase.question(allowed.get(0).id()));
    }

    /** 지금 낼 수 있는 질문들. closing 이면 마무리 질문만, 아니면 마무리 질문을 뺀 나머지 */
    private List<KnowledgeQuestion> pool(ExecutiveInterview interview, List<ExecutiveTurn> turns, boolean closing) {
        Set<String> usedTypes = turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN)
                .map(ExecutiveTurn::getQuestionType).collect(Collectors.toSet());
        Set<String> usedCodes = turns.stream().map(ExecutiveTurn::getQuestionCode).filter(code -> code != null).collect(Collectors.toSet());
        boolean experiencedHire = looksExperienced(interview.getBackgroundText());
        return knowledgeBase.questions().stream()
                .filter(question -> !ExecutiveKnowledgeBase.OPENER_TYPE.equals(question.type()))
                .filter(question -> closing == ExecutiveKnowledgeBase.CLOSING_TYPE.equals(question.type()))
                .filter(question -> !usedTypes.contains(question.type()) && !usedCodes.contains(question.id()))
                .filter(question -> question.pressure() <= interview.getPressureLevel())
                .filter(question -> experiencedHire || !"TURNOVER".equals(question.type()))
                .filter(question -> isForThisCompany(question, interview.getCompanyName()))
                .toList();
    }

    private double priority(KnowledgeQuestion question, ExecutiveInterview interview) {
        int flowIndex = TYPE_FLOW.indexOf(question.type());
        double score = flowIndex < 0 ? 0 : (TYPE_FLOW.size() - flowIndex) * 1.0; // 기본 흐름
        long focusOverlap = question.competencies().stream().filter(interview.getFocusCompetencies()::contains).count();
        score += focusOverlap * 4;                                                   // 지난번 약점 역량
        if (question.companies() != null && !question.companies().isEmpty()) {
            score += 5;                                                              // 이 회사에서 보고된 질문
        }
        score += "HIGH".equals(question.reliability()) ? 2 : "MEDIUM".equals(question.reliability()) ? 1 : 0;
        score += "OBSERVED".equals(question.evidenceLevel()) ? 1 : 0;
        score += ThreadLocalRandom.current().nextDouble() * 3;                                   // 같은 면접이 반복되지 않게
        return score;
    }

    private boolean isForThisCompany(KnowledgeQuestion question, String companyName) {
        if (question.companies() == null || question.companies().isEmpty()) {
            return true;
        }
        String wanted = normalize(companyName);
        return question.companies().stream().map(ExecutiveQuestionPlanner::normalize)
                .anyMatch(company -> !company.isEmpty() && (company.contains(wanted) || wanted.contains(company)));
    }

    private static String normalize(String name) {
        return name == null ? "" : name.replace("(주)", "").replaceAll("\\s+", "").toLowerCase();
    }

    private static boolean looksExperienced(String backgroundText) {
        return backgroundText != null && EXPERIENCED_HIRE_HINTS.stream().anyMatch(backgroundText::contains);
    }

    private static CandidateQuestion toCandidate(KnowledgeQuestion question) {
        return new CandidateQuestion(question.id(), question.type(), question.question(), question.intent(), new ArrayList<>(question.competencies()));
    }

    private record ScoredQuestion(KnowledgeQuestion question, double score) {
    }
}
