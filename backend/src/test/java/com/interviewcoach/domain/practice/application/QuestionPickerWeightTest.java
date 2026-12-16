package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.question.domain.Question;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 중요도 가중 출제: 단골 질문이 앞쪽(먼저 출제되는 자리)에 더 많이 오는지 확인한다 */
class QuestionPickerWeightTest {

    private final QuestionPicker questionPicker = new QuestionPicker(null, null);

    @Test
    @DisplayName("중요도가 같은 비율로 섞여 있어도 앞 10%에는 단골 질문이 훨씬 많이 들어온다")
    void importantQuestionsComeFirstMoreOften() {
        // 단골·자주·가끔 각 1000개씩
        List<Question> pool = new ArrayList<>();
        for (int importance = 1; importance <= 3; importance++) {
            for (int i = 0; i < 1000; i++) {
                Question question = mock(Question.class);
                when(question.getImportance()).thenReturn(importance);
                pool.add(question);
            }
        }

        List<Question> ordered = questionPicker.weightedShuffleByImportance(pool);
        List<Question> firstPicks = ordered.subList(0, 300);
        long mustAsk = firstPicks.stream().filter(question -> question.getImportance() == 3).count();
        long rare = firstPicks.stream().filter(question -> question.getImportance() == 1).count();

        // 가중치 4:2:1 이면 기대값은 단골 약 170개, 가끔 약 45개 — 넉넉한 여유를 두고 확인
        assertThat(ordered).hasSize(3000).containsExactlyInAnyOrderElementsOf(pool);
        assertThat(mustAsk).isGreaterThan(130);
        assertThat(rare).isLessThan(80).isGreaterThan(0);
    }
}
