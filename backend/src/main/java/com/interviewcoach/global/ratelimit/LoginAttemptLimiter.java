package com.interviewcoach.global.ratelimit;

import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 아이디 하나에 대한 로그인 시도 횟수 제한 (10분에 10번).
 * IP 기준 제한(RateLimitFilter)은 IP 를 바꿔 가며 시도하면 피할 수 있으므로,
 * 특정 계정의 비밀번호를 무차별 대입하는 공격은 아이디 기준으로 한 번 더 막는다.
 */
@Component
public class LoginAttemptLimiter {

    private static final int ATTEMPTS_PER_WINDOW = 10;
    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int MAX_TRACKED_LOGIN_IDS = 10_000;

    private final Map<String, Bucket> bucketsByLoginId = new ConcurrentHashMap<>();

    /** 시도 1회를 기록한다. 한도를 넘었으면 비밀번호를 확인하지 않고 바로 거절한다. */
    public void recordAttempt(String loginId) {
        if (bucketsByLoginId.size() > MAX_TRACKED_LOGIN_IDS) {
            bucketsByLoginId.clear(); // 메모리 보호 (무료 서버 한 대 규모라 일괄 정리로 충분)
        }
        String normalizedLoginId = loginId == null ? "" : loginId.strip().toLowerCase(Locale.ROOT);
        Bucket attemptBucket = bucketsByLoginId.computeIfAbsent(normalizedLoginId, ignoredKey -> Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(ATTEMPTS_PER_WINDOW).refillGreedy(ATTEMPTS_PER_WINDOW, WINDOW).build())
                .build());
        if (!attemptBucket.tryConsume(1)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
    }
}
