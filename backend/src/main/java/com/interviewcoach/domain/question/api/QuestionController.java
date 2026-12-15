package com.interviewcoach.domain.question.api;

import com.interviewcoach.domain.question.application.QuestionQueryService;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.dto.CategoryResponse;
import com.interviewcoach.domain.question.dto.QuestionStudyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 질문 은행 API.
 * <pre>
 * GET /api/questions/categories       : 분야 목록과 분야별 질문 수
 * GET /api/questions?category=JAVA    : 공부용 질문 목록 (모범답안 포함)
 * </pre>
 */
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionQueryService questionQueryService;

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return questionQueryService.findCategories();
    }

    @GetMapping
    public List<QuestionStudyResponse> questions(@RequestParam(required = false) QuestionCategory category) {
        return questionQueryService.findQuestionsForStudy(category);
    }
}
