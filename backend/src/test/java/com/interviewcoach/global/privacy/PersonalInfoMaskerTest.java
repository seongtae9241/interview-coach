package com.interviewcoach.global.privacy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalInfoMaskerTest {

    @Test
    @DisplayName("이메일·휴대전화·유선전화·주민등록번호·카드번호를 가린다")
    void masksPersonalInfo() {
        String answer = "연락은 hong.gildong@example.co.kr 이나 010-1234-5678, 02-123-4567 로 주세요. "
                + "주민번호 900101-1234567, 카드 1234 5678 9012 3456, +82 10 9876 5432";

        assertThat(PersonalInfoMasker.mask(answer))
                .isEqualTo("연락은 [이메일] 이나 [전화번호], [전화번호] 로 주세요. "
                        + "주민번호 [주민등록번호], 카드 [카드번호], [전화번호]");
    }

    @Test
    @DisplayName("면접 답변에 흔한 숫자(포트, 버전, 날짜, 복잡도)는 그대로 둔다")
    void keepsTechnicalNumbers() {
        String answer = "8080 포트, Java 21, 2024-05-01 배포, O(N log N), 192.168.0.1, 1초에 1억 번, HTTP 404";

        assertThat(PersonalInfoMasker.mask(answer)).isEqualTo(answer);
    }

    @Test
    @DisplayName("null 과 빈 문자열은 그대로 돌려준다")
    void handlesEmpty() {
        assertThat(PersonalInfoMasker.mask(null)).isNull();
        assertThat(PersonalInfoMasker.mask("")).isEmpty();
    }
}
