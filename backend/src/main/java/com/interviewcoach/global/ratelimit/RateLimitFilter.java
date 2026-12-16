package com.interviewcoach.global.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.error.ErrorResponse;
import com.interviewcoach.global.security.LoginMember;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 짧은 시간에 몰리는 요청을 막는 토큰 버킷 필터.
 * <ul>
 *   <li>로그인·회원가입: IP 당 1분에 10번 (비밀번호 무차별 대입 방지. 아이디 기준 제한은 LoginAttemptLimiter)</li>
 *   <li>AI 첨삭·학습 계획·회사 분석: 회원당 1분에 5번 (API 비용 폭주 방지. 계정별 비용 한도는 AiBudgetService 가 따로 막는다)</li>
 * </ul>
 * 서버 한 대(무료 호스팅) 기준이라 메모리 맵을 쓴다. 서버가 여러 대가 되면 Redis 기반 버킷으로 바꿔야 한다.
 */
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final ObjectMapper objectMapper;
    private final Map<String, Bucket> authenticationBucketsByClientIp = new ConcurrentHashMap<>();
    private final Map<String, Bucket> aiBucketsByMemberId = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestPath = request.getRequestURI();
        boolean isWriteRequest = "POST".equalsIgnoreCase(request.getMethod());

        if (isWriteRequest && (requestPath.equals("/api/auth/login") || requestPath.equals("/api/auth/signup"))) {
            if (!consumeToken(authenticationBucketsByClientIp, resolveClientIp(request), 10)) {
                writeTooManyRequests(response);
                return;
            }
        }
        if (isWriteRequest && (requestPath.endsWith("/ai-feedback") || requestPath.equals("/api/reports/study-plan") || requestPath.equals("/api/company-research"))) {
            if (!consumeToken(aiBucketsByMemberId, currentMemberKey(request), 5)) {
                writeTooManyRequests(response);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean consumeToken(Map<String, Bucket> bucketsByKey, String bucketKey, int requestsPerMinute) {
        if (bucketsByKey.size() > MAX_TRACKED_KEYS) {
            bucketsByKey.clear(); // 메모리 보호: 오래된 키를 일괄 정리 (정밀한 LRU 까지는 필요 없는 규모)
        }
        Bucket requestBucket = bucketsByKey.computeIfAbsent(bucketKey, ignoredKey -> Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(requestsPerMinute).refillGreedy(requestsPerMinute, Duration.ofMinutes(1)).build())
                .build());
        return requestBucket.tryConsume(1);
    }

    private String currentMemberKey(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginMember loginMember) {
            return "member:" + loginMember.memberId();
        }
        return "ip:" + resolveClientIp(request);
    }

    /**
     * 요청한 사람의 실제 IP.
     * X-Forwarded-For 는 클라이언트가 마음대로 넣을 수 있고 Render 는 그 값을 지우지 않고 뒤에 덧붙이기만 해서, 그대로 믿으면 IP 를 위조해 제한을 피할 수 있다.
     * Render 앞단의 Cloudflare 는 CF-Connecting-IP 를 실제 접속 IP 로 덮어쓰므로 이 값을 우선 쓴다. (로컬처럼 Cloudflare 가 없으면 접속 주소 사용)
     */
    private String resolveClientIp(HttpServletRequest request) {
        String cloudflareClientIp = request.getHeader("CF-Connecting-IP");
        if (cloudflareClientIp != null && cloudflareClientIp.matches("[0-9A-Fa-f.:]{3,45}")) {
            return cloudflareClientIp;
        }
        return request.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletResponse response) throws IOException {
        response.setStatus(ErrorCode.TOO_MANY_REQUESTS.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ErrorResponse.of(ErrorCode.TOO_MANY_REQUESTS)));
    }
}
