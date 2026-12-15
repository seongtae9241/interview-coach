package com.interviewcoach.domain.practice;

import com.interviewcoach.domain.practice.application.KeywordAnswerGrader;
import com.interviewcoach.domain.practice.domain.KeywordGradingResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordAnswerGraderTest {

    private final KeywordAnswerGrader keywordAnswerGrader = new KeywordAnswerGrader();

    @Test
    @DisplayName("동의어 그룹 중 하나만 말해도 그 개념은 맞힌 것으로 본다")
    void synonymInGroupCountsAsMatched() {
        List<List<String>> keywordGroups = List.of(List.of("트랜잭션", "transaction"), List.of("격리 수준", "isolation"));

        KeywordGradingResult gradingResult = keywordAnswerGrader.grade(
                "하나의 Transaction 안에서 isolation level 을 높이면 동시성은 떨어지지만 일관성은 좋아집니다.", keywordGroups);

        assertThat(gradingResult.score()).isEqualTo(100);
        assertThat(gradingResult.matchedKeywords()).containsExactly("트랜잭션", "격리 수준");
    }

    @Test
    @DisplayName("'비동기'라고 말했으면 '동기' 키워드는 맞힌 것으로 치지 않는다")
    void negatedKeywordIsNotMatched() {
        List<List<String>> keywordGroups = List.of(List.of("동기"), List.of("비동기"));

        KeywordGradingResult gradingResult = keywordAnswerGrader.grade(
                "작업이 끝날 때까지 기다리지 않고 다음 일을 처리하는 비동기 방식으로 처리하면 응답성이 좋아집니다.", keywordGroups);

        assertThat(gradingResult.matchedKeywords()).containsExactly("비동기");
        assertThat(gradingResult.missingKeywords()).containsExactly("동기");
    }

    @Test
    @DisplayName("너무 짧은 답변은 키워드를 다 말해도 40점을 넘지 못한다")
    void shortAnswerIsCapped() {
        KeywordGradingResult gradingResult = keywordAnswerGrader.grade("트랜잭션 격리", List.of(List.of("트랜잭션"), List.of("격리")));

        assertThat(gradingResult.score()).isEqualTo(40);
    }
}
