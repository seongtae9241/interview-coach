package com.interviewcoach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 면접 코치 애플리케이션 시작점.
 *
 * <p>패키지 구조 (도메인 중심 + 도메인 내부는 MVC 계층)
 * <pre>
 * com.interviewcoach
 *  ├─ global      : 여러 도메인이 함께 쓰는 설정·보안·예외·공통 엔티티
 *  └─ domain
 *      ├─ member    : 회원가입 / 로그인
 *      ├─ question  : 면접 질문 은행 (시드 JSON → DB)
 *      ├─ practice  : 모의 면접 세션, 답변 기록, 복습 일정
 *      ├─ feedback  : AI 답변 첨삭 (Claude API, 키는 서버에만)
 *      └─ report    : 약점 분석 리포트, AI 학습 계획
 * 각 도메인 안: api(Controller) → application(Service) → domain(Entity·Repository), dto, infrastructure(외부 연동)
 * </pre>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class InterviewCoachApplication {

    public static void main(String[] args) {
        SpringApplication.run(InterviewCoachApplication.class, args);
    }
}
