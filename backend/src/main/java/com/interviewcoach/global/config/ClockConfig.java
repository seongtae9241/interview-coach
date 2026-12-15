package com.interviewcoach.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * 현재 시각을 주입받아 쓰도록 Clock 을 빈으로 둔다.
 * 복습 일정처럼 "지금"에 의존하는 로직을 테스트에서 고정된 시각으로 검증할 수 있게 하기 위함.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock applicationClock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}
