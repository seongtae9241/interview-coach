package com.interviewcoach.domain.practice.api;

import com.interviewcoach.domain.practice.application.WrongAnswerNoteService;
import com.interviewcoach.domain.practice.dto.WrongAnswerNoteResponse;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.global.security.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 오답 노트 API.
 * <pre>
 * GET /api/wrong-answers                         아직 다시 맞히지 못한 오답
 * GET /api/wrong-answers?includeResolved=true    다시 맞힌 것까지 전부
 * GET /api/wrong-answers?category=JAVA           분야별
 * </pre>
 * 오답만 다시 풀기는 POST /api/interviews 에 wrongOnly=true 를 보내 시작한다.
 */
@RestController
@RequestMapping("/api/wrong-answers")
@RequiredArgsConstructor
public class WrongAnswerNoteController {

    private final WrongAnswerNoteService wrongAnswerNoteService;

    @GetMapping
    public WrongAnswerNoteResponse wrongAnswerNote(@AuthenticationPrincipal LoginMember loginMember,
                                                   @RequestParam(required = false) QuestionCategory category,
                                                   @RequestParam(defaultValue = "false") boolean includeResolved) {
        return wrongAnswerNoteService.findWrongAnswerNote(loginMember.memberId(), category, includeResolved);
    }
}
