package com.interviewcoach.domain.practice.api;

import com.interviewcoach.domain.practice.application.InterviewSessionService;
import com.interviewcoach.domain.practice.dto.AnswerResultResponse;
import com.interviewcoach.domain.practice.dto.InterviewSessionResponse;
import com.interviewcoach.domain.practice.dto.MultipleChoiceAnswerRequest;
import com.interviewcoach.domain.practice.dto.SessionListItemResponse;
import com.interviewcoach.domain.practice.dto.SessionSummaryResponse;
import com.interviewcoach.domain.practice.dto.StartInterviewRequest;
import com.interviewcoach.domain.practice.dto.SubjectiveAnswerRequest;
import com.interviewcoach.global.security.LoginMember;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 모의 면접 API.
 * <pre>
 * POST /api/interviews                                       면접 시작
 * GET  /api/interviews                                       최근 면접 목록
 * GET  /api/interviews/{id}                                  진행 상태 + 지금 질문
 * POST /api/interviews/{id}/items/{sequence}/choice          객관식 답변
 * POST /api/interviews/{id}/items/{sequence}/answer          주관식 답변
 * POST /api/interviews/{id}/next                             다음 질문 (답 안 했으면 패스)
 * POST /api/interviews/{id}/finish                           면접 종료
 * GET  /api/interviews/{id}/summary                          총평
 * </pre>
 */
@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewSessionController {

    private final InterviewSessionService interviewSessionService;

    @PostMapping
    public InterviewSessionResponse start(@AuthenticationPrincipal LoginMember loginMember,
                                          @Valid @RequestBody StartInterviewRequest startRequest) {
        return interviewSessionService.startInterview(loginMember.memberId(), startRequest);
    }

    @GetMapping
    public List<SessionListItemResponse> recentInterviews(@AuthenticationPrincipal LoginMember loginMember) {
        return interviewSessionService.findRecentInterviews(loginMember.memberId());
    }

    @GetMapping("/{sessionId}")
    public InterviewSessionResponse interview(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long sessionId) {
        return interviewSessionService.getInterview(loginMember.memberId(), sessionId);
    }

    @PostMapping("/{sessionId}/items/{sequence}/choice")
    public AnswerResultResponse answerMultipleChoice(@AuthenticationPrincipal LoginMember loginMember,
                                                     @PathVariable Long sessionId, @PathVariable int sequence,
                                                     @Valid @RequestBody MultipleChoiceAnswerRequest answerRequest) {
        return interviewSessionService.answerMultipleChoice(loginMember.memberId(), sessionId, sequence, answerRequest.choiceId());
    }

    @PostMapping("/{sessionId}/items/{sequence}/answer")
    public AnswerResultResponse answerSubjective(@AuthenticationPrincipal LoginMember loginMember,
                                                 @PathVariable Long sessionId, @PathVariable int sequence,
                                                 @Valid @RequestBody SubjectiveAnswerRequest answerRequest) {
        return interviewSessionService.answerSubjective(loginMember.memberId(), sessionId, sequence, answerRequest.answerText());
    }

    @PostMapping("/{sessionId}/next")
    public InterviewSessionResponse next(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long sessionId,
                                         @RequestParam(required = false) Integer fromSequence) {
        return interviewSessionService.moveToNextQuestion(loginMember.memberId(), sessionId, fromSequence);
    }

    @PostMapping("/{sessionId}/finish")
    public SessionSummaryResponse finish(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long sessionId) {
        return interviewSessionService.finishInterview(loginMember.memberId(), sessionId);
    }

    @GetMapping("/{sessionId}/summary")
    public SessionSummaryResponse summary(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long sessionId) {
        return interviewSessionService.getSummary(loginMember.memberId(), sessionId);
    }
}
