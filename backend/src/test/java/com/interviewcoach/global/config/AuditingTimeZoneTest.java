package com.interviewcoach.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.interviewcoach.domain.feedback.domain.StudyPlan;
import com.interviewcoach.domain.feedback.domain.StudyPlanRepository;
import com.interviewcoach.domain.member.domain.Member;
import com.interviewcoach.domain.member.domain.MemberRepository;

/**
 * 서버 OS 시간대가 UTC 여도 createdAt 은 애플리케이션 시계(Asia/Seoul) 기준으로 저장되어야 한다.
 * (어긋나면 '오늘 AI 사용 횟수'·'1시간 내 학습 계획 재사용'이 틀어진다 — 운영에서 실제로 발생했던 버그)
 */
@SpringBootTest
@ActiveProfiles("local")
class AuditingTimeZoneTest {

    @Autowired
    private StudyPlanRepository studyPlanRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    void createdAt_은_서버_시간대와_상관없이_서울_시각으로_기록된다() {
        TimeZone originalTimeZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("UTC")); // 운영 서버와 같은 조건
        try {
            Member savedMember = memberRepository.save(Member.register("tz" + System.nanoTime() % 1_000_000, "hash", "시간대", null));
            StudyPlan savedPlan = studyPlanRepository.save(StudyPlan.create(savedMember.getId(), "{}", "test-model"));
            // Member 도 BaseTimeEntity 라면 같은 기준이어야 한다
            assertThat(Duration.between(savedMember.getCreatedAt(), LocalDateTime.now(ZoneId.of("Asia/Seoul"))).abs()).isLessThan(Duration.ofMinutes(1));
            LocalDateTime seoulNow = LocalDateTime.now(ZoneId.of("Asia/Seoul"));
            assertThat(Duration.between(savedPlan.getCreatedAt(), seoulNow).abs()).isLessThan(Duration.ofMinutes(1));
        } finally {
            TimeZone.setDefault(originalTimeZone);
        }
    }
}
