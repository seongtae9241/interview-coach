package com.interviewcoach.domain.feedback.api;

import com.interviewcoach.domain.feedback.application.AiFeedbackService;
import com.interviewcoach.domain.feedback.dto.AiFeedbackResponse;
import com.interviewcoach.domain.feedback.dto.AiStatusResponse;
import com.interviewcoach.global.security.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 첨삭 API.
 * <pre>
 * GET  /api/ai/status                          AI 사용 가능 여부, 이 계정의 남은 AI 예산
 * GET  /api/answers/{id}/ai-feedback           저장된 첨삭 (없으면 204)
 * POST /api/answers/{id}/ai-feedback           첨삭 요청 (이미 있으면 저장본)
 * </pre>
 */
@RestController
@RequiredArgsConstructor
public class AiFeedbackController {

    private final AiFeedbackService aiFeedbackService;

    @GetMapping("/api/ai/status")
    public AiStatusResponse status(@AuthenticationPrincipal LoginMember loginMember) {
        return aiFeedbackService.getStatus(loginMember.memberId());
    }

    @GetMapping("/api/answers/{answerRecordId}/ai-feedback")
    public ResponseEntity<AiFeedbackResponse> feedback(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long answerRecordId) {
        return aiFeedbackService.findFeedback(loginMember.memberId(), answerRecordId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/api/answers/{answerRecordId}/ai-feedback")
    public AiFeedbackResponse requestFeedback(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long answerRecordId) {
        return aiFeedbackService.requestFeedback(loginMember.memberId(), answerRecordId);
    }
}
