package com.interviewcoach.domain.executive.api;

import com.interviewcoach.domain.executive.application.ExecutiveInterviewService;
import com.interviewcoach.domain.executive.dto.ExecutiveAnswerRequest;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewListItemResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewResponse;
import com.interviewcoach.domain.executive.dto.StartExecutiveInterviewRequest;
import com.interviewcoach.global.security.LoginMember;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 임원 면접 시뮬레이션 API.
 * GET  /api/executive-interviews                                   : 내 임원 면접 목록
 * POST /api/executive-interviews                                   : 시작 (첫 질문 포함, 201)
 * GET  /api/executive-interviews/{id}                              : 진행 상태 (실전 모드는 끝나기 전까지 평가 숨김)
 * POST /api/executive-interviews/{id}/turns/{turnId}/answers       : 답변 → 즉시 평가 (다시 답하기도 같은 주소)
 * POST /api/executive-interviews/{id}/next                         : 다음 질문 (꼬리 질문 또는 다음 본 질문)
 * POST /api/executive-interviews/{id}/finish                       : 종료 + 종합 평가
 */
@RestController
@RequestMapping("/api/executive-interviews")
@RequiredArgsConstructor
public class ExecutiveInterviewController {

    private final ExecutiveInterviewService executiveInterviewService;

    @GetMapping
    public List<ExecutiveInterviewListItemResponse> list(@AuthenticationPrincipal LoginMember loginMember) {
        return executiveInterviewService.list(loginMember.memberId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExecutiveInterviewResponse start(@AuthenticationPrincipal LoginMember loginMember,
                                            @Valid @RequestBody StartExecutiveInterviewRequest request) {
        return executiveInterviewService.start(loginMember.memberId(), request);
    }

    @GetMapping("/{interviewId}")
    public ExecutiveInterviewResponse detail(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long interviewId) {
        return executiveInterviewService.find(loginMember.memberId(), interviewId);
    }

    @PostMapping("/{interviewId}/turns/{turnId}/answers")
    public ExecutiveInterviewResponse answer(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long interviewId,
                                             @PathVariable Long turnId, @Valid @RequestBody ExecutiveAnswerRequest request) {
        return executiveInterviewService.answer(loginMember.memberId(), interviewId, turnId, request);
    }

    @PostMapping("/{interviewId}/next")
    public ExecutiveInterviewResponse next(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long interviewId) {
        return executiveInterviewService.next(loginMember.memberId(), interviewId);
    }

    @PostMapping("/{interviewId}/finish")
    public ExecutiveInterviewResponse finish(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long interviewId) {
        return executiveInterviewService.finish(loginMember.memberId(), interviewId);
    }
}
