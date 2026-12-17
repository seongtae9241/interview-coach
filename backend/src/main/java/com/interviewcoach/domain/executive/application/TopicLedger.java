package com.interviewcoach.domain.executive.application;

import com.interviewcoach.domain.executive.domain.ExecutiveAnswer;
import com.interviewcoach.domain.executive.domain.ExecutiveInterview;
import com.interviewcoach.domain.executive.domain.ExecutiveTurn;
import com.interviewcoach.domain.executive.domain.TurnKind;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput.Issue;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput.ResolvedIssue;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput.Verification;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * 주제 하나(본 질문 + 그 꼬리 질문들)의 검증 장부를 대화 기록에서 다시 만든다. DB 에 따로 저장하지 않는다.
 *
 * <ul>
 *   <li>각 답변의 평가(evaluation_json)에 AI 가 쓴 verification 이 들어 있다: 아직 확인 안 된 의문(openIssues), 이번 답으로 풀린 의문(resolvedIssues)</li>
 *   <li>꼬리 질문 턴이 무엇을 확인하려던 것인지는, 그 질문을 만든 직전 답변의 next.targetIssueId 다</li>
 * </ul>
 *
 * <p>서버는 이 장부로 꼬리 질문을 걸러 낸다. 목표는 "질문을 많이 하는 면접관"이 아니라 "필요한 것만 묻는 면접관"이다.
 * <ol>
 *   <li>충분히 답했으면(SUFFICIENT) 묻지 않는다</li>
 *   <li>평가에 영향이 적은(LOW) 의문으로는 묻지 않는다</li>
 *   <li>같은 의문은 두 번까지만 묻는다. 두 번 물어도 안 풀리면 "확인되지 않음"으로 남기고 넘어간다 (표현만 바꿔 계속 묻지 않음)</li>
 *   <li>모욕·단정으로 들리는 질문은 쓰지 않는다 (검증은 하되 공격하지 않는다)</li>
 * </ol>
 * 꼬리 질문 개수에는 정해진 한도가 없다. 확인할 의문이 남았으면 묻고, 없으면 묻지 않는다.
 * 다만 AI 가 의문을 계속 새로 만들어 내는 오작동에 대비해 주제 하나에 {@link #RUNAWAY_GUARD} 번이 넘으면 멈춘다 (면접 설계상의 한도가 아니라 안전장치).
 */
public record TopicLedger(
        ExecutiveTurn mainTurn,
        List<ExecutiveTurn> turns,
        int followUpsAsked,
        Map<String, Integer> timesAsked,
        List<ResolvedIssue> resolved,
        Verification latest,
        String currentTargetIssueId
) {

    /** 같은 의문을 이 횟수만큼 물었으면 더 묻지 않는다 (두 번째는 핵심만 직접 묻는다) */
    public static final int MAX_ASKS_PER_ISSUE = 2;

    /** 오작동 안전장치: 주제 하나의 꼬리 질문이 이만큼 쌓이면 다음 주제로 */
    public static final int RUNAWAY_GUARD = 8;

    /** 질문에 이런 말이 있으면 검증이 아니라 공격이다. 쓰지 않고 다음 질문으로 넘어간다 */
    private static final List<String> HOSTILE_PHRASES = List.of(
            "거짓말", "말이 안 되", "말도 안 되", "믿을 수가 없", "믿기 어렵", "한심", "실망스럽", "그것도 모르", "변명", "수준 이하", "핑계");

    /**
     * @param turns          면접의 모든 턴 (순서대로)
     * @param answersByTurn  턴별 답변 (시도 순서대로)
     * @param upToTurn       이 턴까지의 기록만 본다 (이 턴을 포함). 이 턴이 속한 주제의 장부를 만든다
     * @param includeUpTo    upToTurn 의 답변까지 장부에 넣을지 (평가를 요청하기 전이면 false)
     */
    public static TopicLedger of(List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn, ExecutiveTurn upToTurn,
                                 boolean includeUpTo, Function<ExecutiveAnswer, AnswerEvaluationOutput> reader) {
        Long mainTurnId = upToTurn.mainTurnId();
        List<ExecutiveTurn> topicTurns = turns.stream()
                .filter(turn -> mainTurnId.equals(turn.mainTurnId()))
                .filter(turn -> turn.getSequenceNo() <= upToTurn.getSequenceNo())
                .toList();
        ExecutiveTurn mainTurn = topicTurns.isEmpty() ? upToTurn : topicTurns.get(0);

        Map<String, Integer> timesAsked = new LinkedHashMap<>();
        String currentTarget = null;
        for (ExecutiveTurn turn : topicTurns) {
            if (turn.getKind() != TurnKind.FOLLOW_UP) {
                continue;
            }
            String target = targetOf(turn, turns, answersByTurn, reader);
            if (target != null) {
                timesAsked.merge(target, 1, Integer::sum);
            }
            if (turn.getId().equals(upToTurn.getId())) {
                currentTarget = target;
            }
        }

        List<ResolvedIssue> resolved = new ArrayList<>();
        Verification latest = null;
        for (ExecutiveTurn turn : topicTurns) {
            if (!includeUpTo && turn.getId().equals(upToTurn.getId())) {
                break;
            }
            Optional<AnswerEvaluationOutput> evaluation = latestEvaluation(answersByTurn.get(turn.getId()), reader);
            Verification verification = evaluation.map(AnswerEvaluationOutput::verification).orElse(null);
            if (verification != null) {
                if (verification.resolvedIssues() != null) {
                    resolved.addAll(verification.resolvedIssues().stream().filter(issue -> issue != null && issue.id() != null).toList());
                }
                latest = verification;
            }
        }
        int followUpsAsked = (int) topicTurns.stream().filter(turn -> turn.getKind() == TurnKind.FOLLOW_UP).count();
        return new TopicLedger(mainTurn, topicTurns, followUpsAsked, timesAsked, resolved, latest, currentTarget);
    }

    /** 꼬리 질문 턴이 확인하려던 의문 id: 바로 앞 턴의 마지막 답변 평가가 제안한 targetIssueId */
    static String targetOf(ExecutiveTurn followUpTurn, List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn,
                           Function<ExecutiveAnswer, AnswerEvaluationOutput> reader) {
        return turns.stream()
                .filter(turn -> turn.getSequenceNo() == followUpTurn.getSequenceNo() - 1)
                .findFirst()
                .flatMap(previous -> latestEvaluation(answersByTurn.get(previous.getId()), reader))
                .map(AnswerEvaluationOutput::next)
                .map(AnswerEvaluationOutput.NextStep::targetIssueId)
                .map(TopicLedger::normalizeId)
                .orElse(null);
    }

    static Optional<AnswerEvaluationOutput> latestEvaluation(List<ExecutiveAnswer> attempts, Function<ExecutiveAnswer, AnswerEvaluationOutput> reader) {
        if (attempts == null || attempts.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(reader.apply(attempts.get(attempts.size() - 1)));
    }

    public int timesAsked(String issueId) {
        return issueId == null ? 0 : timesAsked.getOrDefault(normalizeId(issueId), 0);
    }

    /**
     * AI 가 꼬리 질문을 제안했을 때, 서버 규칙으로 막아야 하면 그 이유를, 괜찮으면 null 을 돌려준다.
     *
     * @param evaluation 방금 답변의 평가 (verification 이 없으면 예전 평가라 장부 규칙을 적용하지 않는다)
     */
    public String followUpBlockReason(ExecutiveInterview interview, AnswerEvaluationOutput evaluation) {
        AnswerEvaluationOutput.NextStep next = evaluation == null ? null : evaluation.next();
        if (next == null || next.question() == null || next.question().isBlank()) {
            return "질문 문장이 없음";
        }
        if (isHostile(next.question())) {
            return "모욕·단정으로 들리는 질문";
        }
        Verification verification = evaluation.verification();
        if (verification == null) { // 장부가 없던 예전 평가: 예전 한도만
            return followUpsAsked < interview.legacyMaxFollowUpsPerMain() ? null : "꼬리 질문 한도";
        }
        if (followUpsAsked >= RUNAWAY_GUARD) {
            return "안전장치: 한 주제의 꼬리 질문이 너무 많음";
        }
        if ("SUFFICIENT".equalsIgnoreCase(strip(verification.answerState()))) {
            return "충분히 답함";
        }
        Optional<Issue> target = targetIssue(verification, next.targetIssueId());
        if (target.isEmpty()) {
            return "확인할 의문이 없음";
        }
        if ("LOW".equalsIgnoreCase(strip(target.get().importance()))) {
            return "평가에 영향이 적은 의문";
        }
        int asked = timesAsked(target.get().id());
        if (asked >= MAX_ASKS_PER_ISSUE) {
            return "같은 의문을 이미 " + asked + "번 물음";
        }
        return null;
    }

    /** 제안된 targetIssueId 의 의문. id 가 비었거나 틀렸으면 남은 의문 중 가장 중요한 것 (AI 가 id 를 빠뜨린 경우) */
    static Optional<Issue> targetIssue(Verification verification, String targetIssueId) {
        List<Issue> open = verification.openIssues() == null ? List.of()
                : verification.openIssues().stream().filter(issue -> issue != null && issue.id() != null && !issue.id().isBlank()).toList();
        String wanted = normalizeId(targetIssueId);
        return open.stream().filter(issue -> normalizeId(issue.id()).equals(wanted)).findFirst()
                .or(() -> open.stream().filter(issue -> "HIGH".equalsIgnoreCase(strip(issue.importance()))).findFirst())
                .or(() -> open.stream().filter(issue -> "MEDIUM".equalsIgnoreCase(strip(issue.importance()))).findFirst());
    }

    static boolean isHostile(String question) {
        String compact = question.replace(" ", "");
        return HOSTILE_PHRASES.stream().anyMatch(phrase -> compact.contains(phrase.replace(" ", "")));
    }

    static String normalizeId(String id) {
        return id == null ? "" : id.strip().toLowerCase(Locale.ROOT);
    }

    private static String strip(String value) {
        return value == null ? "" : value.strip();
    }
}
