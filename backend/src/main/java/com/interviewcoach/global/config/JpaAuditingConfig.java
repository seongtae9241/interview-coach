package com.interviewcoach.global.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * BaseTimeEntity 의 createdAt 자동 기록을 켠다. (테스트 슬라이스와 분리하려고 메인 클래스가 아닌 별도 설정으로 둠)
 *
 * <p>createdAt 을 서버 OS 시간대가 아니라 애플리케이션 시계(Asia/Seoul)로 기록한다.
 * 운영 서버(Render)는 UTC 라서, 기본값으로 두면 저장 시각이 9시간 어긋나
 * "오늘 AI 사용 횟수"와 "1시간 안의 학습 계획 재사용" 계산이 틀어졌다.
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaAuditingConfig {

    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock applicationClock) {
        return () -> Optional.of(LocalDateTime.now(applicationClock));
    }
}
