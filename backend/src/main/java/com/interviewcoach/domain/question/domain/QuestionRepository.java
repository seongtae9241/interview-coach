package com.interviewcoach.domain.question.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    Optional<Question> findByCode(String code);

    /** 시드 동기화용: 여러 코드를 한 번에 조회 */
    List<Question> findByCodeIn(Collection<String> codes);

    List<Question> findAllByCategoryInOrderByCodeAsc(Collection<QuestionCategory> categories);

    List<Question> findAllByOrderByCodeAsc();

    /** 보기까지 한 번에 가져온다 (출제·채점 시 N+1 방지) */
    @Query("select distinct question from Question question left join fetch question.choices where question.id = :questionId")
    Optional<Question> findWithChoicesById(@Param("questionId") Long questionId);

    /** 분야별 질문 수 (리포트에서 "전체 중 몇 개를 풀었는지" 계산용) */
    @Query("select question.category as category, count(question) as questionCount from Question question group by question.category")
    List<CategoryQuestionCount> countByCategory();

    interface CategoryQuestionCount {
        QuestionCategory getCategory();

        long getQuestionCount();
    }
}
