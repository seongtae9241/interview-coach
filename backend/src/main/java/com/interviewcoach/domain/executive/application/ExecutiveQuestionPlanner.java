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
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * 다음 본 질문 후보를 고른다. 질문 "주제"는 AI 가 아니라 서버가 정한다 → 면접이 한쪽으로 쏠리거나 엉뚱한 질문이 나오지 않는다.
 *
 * <p>규칙
 * <ul>
 *   <li>한 면접에서 같은 유형(지원 동기, 갈등 ...)은 한 번만</li>
 *   <li>면접 압박 강도보다 센 질문은 내지 않는다</li>
 *   <li>임원 면접에서 자주 나오는 흐름(지원 동기 → 성과 → 갈등·실패 → 가치관 → 장기 목표)을 기본 순서로 삼는다</li>
 *   <li>지난 면접에서 약했던 역량을 보는 질문, 지원 회사에서 실제로 보고된 질문, 근거가 많은 질문에 가산점</li>
 *   <li>마지막 본 질문은 "마지막으로 하고 싶은 말" (본 질문이 4개 이상일 때)</li>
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

    private final ExecutiveKnowledgeBase knowledgeBase;
    private final RandomGenerator randomGenerator = RandomGenerator.getDefault();

    /** AI 에게 보여 줄 다음 본 질문 후보 (유형이 서로 다른 최대 4개). 남은 본 질문이 없으면 빈 목록 */
    public List<CandidateQuestion> candidates(ExecutiveInterview interview, List<ExecutiveTurn> turns) {
        int mainQuestionsRemaining = mainQuestionsRemaining(interview, turns);
        if (mainQuestionsRemaining <= 0) {
            return List.of();
        }
        boolean lastMain = mainQuestionsRemaining == 1 && interview.getPlannedMainQuestions() >= 4;
        Set<String> usedTypes = turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN)
                .map(ExecutiveTurn::getQuestionType).collect(Collectors.toSet());
        Set<String> usedCodes = turns.stream().map(ExecutiveTurn::getQuestionCode).filter(code -> code != null).collect(Collectors.toSet());
        boolean experiencedHire = looksExperienced(interview.getBackgroundText());

        List<KnowledgeQuestion> pool = knowledgeBase.questions().stream()
                .filter(question -> !ExecutiveKnowledgeBase.OPENER_TYPE.equals(question.type()))
                .filter(question -> lastMain == ExecutiveKnowledgeBase.CLOSING_TYPE.equals(question.type()))
                .filter(question -> !usedTypes.contains(question.type()) && !usedCodes.contains(question.id()))
                .filter(question -> question.pressure() <= interview.getPressureLevel())
                .filter(question -> experiencedHire || !"TURNOVER".equals(question.type()))
                .filter(question -> isForThisCompany(question, interview.getCompanyName()))
                .toList();

        // 유형마다 가장 점수가 높은 질문 하나씩
        Map<String, ScoredQuestion> bestPerType = new LinkedHashMap<>();
        for (KnowledgeQuestion question : pool) {
            ScoredQuestion scored = new ScoredQuestion(question, priority(question, interview));
            bestPerType.merge(question.type(), scored, (current, challenger) -> challenger.score() > current.score() ? challenger : current);
        }
        return bestPerType.values().stream()
                .sorted(Comparator.comparingDouble(ScoredQuestion::score).reversed())
                .limit(MAX_CANDIDATES)
                .map(scored -> toCandidate(scored.question()))
                .toList();
    }

    /** AI 가 고른 질문 ID 가 지금 낼 수 있는 질문인지 확인하고, 아니면 서버 1순위 후보로 바꾼다 */
    public Optional<KnowledgeQuestion> resolveMainQuestion(String proposedQuestionId, ExecutiveInterview interview, List<ExecutiveTurn> turns) {
        List<CandidateQuestion> allowed = candidates(interview, turns);
        if (allowed.isEmpty()) {
            return Optional.empty();
        }
        Set<String> usedTypes = turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN)
                .map(ExecutiveTurn::getQuestionType).collect(Collectors.toSet());
        Optional<KnowledgeQuestion> proposed = knowledgeBase.question(proposedQuestionId)
                .filter(question -> !ExecutiveKnowledgeBase.OPENER_TYPE.equals(question.type()))
                .filter(question -> !usedTypes.contains(question.type()))
                .filter(question -> question.pressure() <= interview.getPressureLevel())
                .filter(question -> isForThisCompany(question, interview.getCompanyName()))
                // 마지막 질문 자리에는 마무리 질문만, 그 전에는 마무리 질문 금지
                .filter(question -> ExecutiveKnowledgeBase.CLOSING_TYPE.equals(question.type())
                        == ExecutiveKnowledgeBase.CLOSING_TYPE.equals(allowed.get(0).type()));
        return proposed.or(() -> knowledgeBase.question(allowed.get(0).id()));
    }

    public int mainQuestionsRemaining(ExecutiveInterview interview, List<ExecutiveTurn> turns) {
        long mainsAsked = turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN).count();
        return (int) Math.max(0, interview.getPlannedMainQuestions() - mainsAsked);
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
        score += randomGenerator.nextDouble() * 3;                                   // 같은 면접이 반복되지 않게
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
