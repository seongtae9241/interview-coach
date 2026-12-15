package com.interviewcoach.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** BaseTimeEntity 의 createdAt 자동 기록을 켠다. (테스트 슬라이스와 분리하려고 메인 클래스가 아닌 별도 설정으로 둠) */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
