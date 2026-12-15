package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.QuestionCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    Optional<AnswerRecord> findByIdAndMemberId(Long answerRecordId, Long memberId);

    /** 답변 모아보기: 분야·방식 필터는 null 이면 전체. 질문을 함께 가져와 목록에서 N+1 이 나지 않게 한다 */
    @Query(value = "select answer from AnswerRecord answer join fetch answer.question question "
            + "where answer.memberId = :memberId "
            + "and (:category is null or question.category = :category) "
            + "and (:answerMode is null or answer.answerMode = :answerMode) "
            + "order by answer.answeredAt desc",
            countQuery = "select count(answer) from AnswerRecord answer join answer.question question "
                    + "where answer.memberId = :memberId "
                    + "and (:category is null or question.category = :category) "
                    + "and (:answerMode is null or answer.answerMode = :answerMode)")
    Page<AnswerRecord> searchHistory(@Param("memberId") Long memberId,
                                     @Param("category") QuestionCategory category,
                                     @Param("answerMode") AnswerMode answerMode,
                                     Pageable pageable);

    @Query("select answer from AnswerRecord answer join fetch answer.question where answer.memberId = :memberId")
    List<AnswerRecord> findAllWithQuestionByMemberId(@Param("memberId") Long memberId);

    List<AnswerRecord> findAllBySessionIdOrderByIdAsc(Long sessionId);

    long countByMemberId(Long memberId);
}
