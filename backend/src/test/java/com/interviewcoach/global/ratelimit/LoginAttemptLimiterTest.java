package com.interviewcoach.global.ratelimit;

import com.interviewcoach.global.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    @Test
    @DisplayName("같은 아이디는 10번까지만 시도할 수 있고, 대소문자·공백을 바꿔도 같은 아이디로 센다")
    void blocksEleventhAttemptOnSameLoginId() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter();
        for (int attempt = 0; attempt < 10; attempt++) {
            limiter.recordAttempt(attempt % 2 == 0 ? "Victim" : " victim ");
        }

        assertThatThrownBy(() -> limiter.recordAttempt("victim")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("다른 아이디의 시도는 서로 영향을 주지 않는다")
    void otherLoginIdsAreIndependent() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter();
        for (int attempt = 0; attempt < 10; attempt++) {
            limiter.recordAttempt("victim");
        }

        assertThatCode(() -> limiter.recordAttempt("someone-else")).doesNotThrowAnyException();
    }
}
