package com.interviewcoach.domain.practice.api;

import com.interviewcoach.domain.practice.application.AnswerHistoryService;
import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.dto.AnswerDetailResponse;
import com.interviewcoach.domain.practice.dto.AnswerHistoryItemResponse;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.global.security.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 답변 모아보기 API.
 * <pre>
 * GET /api/answers?category=JAVA&amp;mode=SUBJECTIVE&amp;page=0   목록 (최신순 20개씩)
 * GET /api/answers/{id}                                    상세
 * </pre>
 */
@RestController
@RequestMapping("/api/answers")
@RequiredArgsConstructor
public class AnswerHistoryController {

    private final AnswerHistoryService answerHistoryService;

    @GetMapping
    public Page<AnswerHistoryItemResponse> history(@AuthenticationPrincipal LoginMember loginMember,
                                                   @RequestParam(required = false) QuestionCategory category,
                                                   @RequestParam(required = false) AnswerMode mode,
                                                   @RequestParam(defaultValue = "0") int page) {
        return answerHistoryService.searchHistory(loginMember.memberId(), category, mode, page);
    }

    @GetMapping("/{answerRecordId}")
    public AnswerDetailResponse detail(@AuthenticationPrincipal LoginMember loginMember, @PathVariable Long answerRecordId) {
        return answerHistoryService.findAnswerDetail(loginMember.memberId(), answerRecordId);
    }
}
