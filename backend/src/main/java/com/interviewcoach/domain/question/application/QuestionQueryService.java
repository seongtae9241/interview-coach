package com.interviewcoach.domain.question.application;

import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.domain.question.dto.CategoryResponse;
import com.interviewcoach.domain.question.dto.QuestionStudyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 질문 은행 조회 전용 서비스 (쓰기 없음) */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionQueryService {

    private final QuestionRepository questionRepository;

    public List<CategoryResponse> findCategories() {
        Map<QuestionCategory, Long> questionCountByCategory = questionRepository.countByCategory().stream()
                .collect(Collectors.toMap(QuestionRepository.CategoryQuestionCount::getCategory,
                        QuestionRepository.CategoryQuestionCount::getQuestionCount));
        return Arrays.stream(QuestionCategory.values())
                .map(category -> CategoryResponse.of(category, questionCountByCategory.getOrDefault(category, 0L)))
                .filter(categoryResponse -> categoryResponse.questionCount() > 0)
                .toList();
    }

    /** category 가 null 이면 전체 */
    public List<QuestionStudyResponse> findQuestionsForStudy(QuestionCategory category) {
        var questions = category == null
                ? questionRepository.findAllByOrderByCodeAsc()
                : questionRepository.findAllByCategoryInOrderByCodeAsc(List.of(category));
        return questions.stream().map(QuestionStudyResponse::from).toList();
    }
}
