package com.interviewcoach.domain.executive.application;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextSimilarityTest {

    @Test
    @DisplayName("추천 답변을 띄어쓰기·문장부호만 바꿔 붙여 넣으면 같은 답변, 자기 말로 다시 쓰면 다른 답변")
    void detectsPastedRecommendation() {
        String recommended = "결론부터 말씀드리면, 저는 공공기관 시스템을 개발·운영하며 사용자 문의에 직접 대응한 개발자입니다. 그 경험으로 고객이 신뢰하는 서비스를 만들고 싶습니다.";
        assertThat(TextSimilarity.dice(recommended, recommended.replace(",", "").replace(" ", "  "))).isGreaterThanOrEqualTo(TextSimilarity.SAME_ANSWER_THRESHOLD);
        assertThat(TextSimilarity.dice(recommended, recommended + " 감사합니다.")).isGreaterThanOrEqualTo(TextSimilarity.SAME_ANSWER_THRESHOLD);
        assertThat(TextSimilarity.dice(recommended, "저는 웹 개발과 고객 대응을 함께 해 왔고, 케이사인에서 기술지원까지 맡고 싶습니다."))
                .isLessThan(TextSimilarity.SAME_ANSWER_THRESHOLD);
        assertThat(TextSimilarity.dice(null, recommended)).isZero();
    }
}
