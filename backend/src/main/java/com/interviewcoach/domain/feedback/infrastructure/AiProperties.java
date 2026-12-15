package com.interviewcoach.domain.feedback.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * AI 첨삭 설정 (application.yml 의 app.ai.*).
 *
 * <p>API 키 보안 원칙
 * <ul>
 *   <li>키는 서버 환경변수 ANTHROPIC_API_KEY 로만 받는다. 코드·설정 파일·깃·프런트 번들 어디에도 두지 않는다.</li>
 *   <li>브라우저는 우리 서버 API 만 부르고, Claude API 는 서버만 부른다 → 키가 네트워크 탭에 보일 일이 없다.</li>
 *   <li>toString 을 덮어써서 실수로 로그에 찍혀도 키가 가려진다.</li>
 * </ul>
 *
 * @param apiKey                 Claude API 키 (없으면 AI 첨삭 대신 키워드 기반 분석만 제공)
 * @param model                  사용할 모델 id
 * @param dailyLimitPerMember    회원당 하루 AI 호출 상한 (비용 보호)
 * @param requestTimeout         Claude API 호출 제한 시간
 */
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(String apiKey, String model, int dailyLimitPerMember, Duration requestTimeout) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public String toString() {
        return "AiProperties[apiKey=" + (isConfigured() ? "****(설정됨)" : "(없음)") + ", model=" + model
                + ", dailyLimitPerMember=" + dailyLimitPerMember + ", requestTimeout=" + requestTimeout + "]";
    }
}
