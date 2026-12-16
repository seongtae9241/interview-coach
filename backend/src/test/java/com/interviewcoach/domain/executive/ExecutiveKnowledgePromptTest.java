package com.interviewcoach.domain.executive;

import com.interviewcoach.domain.executive.infrastructure.ExecutivePrompts;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 내장 지식(평가 기준표·회사 프로필)이 AI 에게 넘어가는 형태를 확인한다. 스프링 없이 JSON 만 읽는다 */
class ExecutiveKnowledgePromptTest {

    private final ExecutiveKnowledgeBase knowledgeBase = new ExecutiveKnowledgeBase();

    @Test
    @DisplayName("OPM 행동 수준은 역량 아래에 L1~L5 로 들어가고, 점수로 환산하지 말라는 주의가 같이 붙는다")
    void behaviorReferencesComeWithCaveat() {
        String block = ExecutivePrompts.knowledgeBlock(knowledgeBase);

        assertThat(block).contains("행동 수준 참고 — OPM Leadership Proficiency Accountability");
        assertThat(block).contains("L5 역할을 정의해 조직의 책임 문화를 만들고");
        assertThat(block).contains("행동 수준 참고 — OPM Leadership Proficiency Integrity/Honesty");
        assertThat(block).contains("점수로 환산하지 않는다");
        assertThat(block).contains("outstanding");
    }

    @Test
    @DisplayName("공식 원문으로 바꾼 회사 프로필은 2차 인용 대신 공식 인재상을 갖는다")
    void officialProfilesReplaceSnippets() {
        var samsung = knowledgeBase.findCompanyProfile("삼성전자 DX").orElseThrow();
        assertThat(samsung.officialFacts()).anySatisfy(fact -> {
            assertThat(fact.fact()).contains("인재상 3가지");
            assertThat(fact.sourceIds()).contains("S-off-samsung-dx-talent");
        });
        assertThat(samsung.officialFacts()).noneSatisfy(fact -> assertThat(fact.sourceIds()).contains("S-jp-sec-talent"));

        var lg = knowledgeBase.findCompanyProfile("LG전자").orElseThrow();
        assertThat(lg.officialFacts()).anySatisfy(fact -> assertThat(fact.fact()).contains("팀워크를 이루며 자율적이고 창의적으로"));
    }
}
