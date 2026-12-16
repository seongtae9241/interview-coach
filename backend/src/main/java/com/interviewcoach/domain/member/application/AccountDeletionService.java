package com.interviewcoach.domain.member.application;

import com.interviewcoach.domain.aiusage.domain.AiUsageChargeRepository;
import com.interviewcoach.domain.member.domain.Member;
import com.interviewcoach.domain.member.domain.MemberRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.ratelimit.LoginAttemptLimiter;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 회원 탈퇴: 그 회원의 개인정보와 학습 기록을 모두 지운다 (개인정보 파기).
 *
 * <p>지우는 것: 회원 정보, 답변 기록, AI 첨삭, 면접 세션, 복습 일정, 학습 계획, 회사 분석(공고·경험 글 포함),
 * 임원 면접(내 배경, 질문, 답변, 평가, 종합 평가).
 * <p>남기는 것: AI 사용 장부의 토큰 수·비용만 회원 표시를 지운 익명 기록으로 남긴다.
 * 서비스 전체 하루 AI 예산 계산에 필요하고, 그 안에는 개인을 알아볼 정보가 없다.
 *
 * <p>여러 도메인의 테이블을 한 번에 지우므로 리포지토리 메서드를 늘리지 않고 SQL 을 순서대로 실행한다.
 * 외래 키 때문에 자식 테이블부터 지운다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountDeletionService {

    private static final List<String> DELETE_STATEMENTS_IN_ORDER = List.of(
            "delete from ai_feedback where member_id = :memberId",
            "delete from interview_session_item where session_id in (select id from interview_session where member_id = :memberId)",
            "delete from answer_record where member_id = :memberId",
            "delete from interview_session where member_id = :memberId",
            "delete from question_progress where member_id = :memberId",
            "delete from study_plan where member_id = :memberId",
            "delete from executive_answer where turn_id in (select t.id from executive_turn t join executive_interview i on t.interview_id = i.id where i.member_id = :memberId)",
            "delete from executive_turn where interview_id in (select id from executive_interview where member_id = :memberId)",
            "delete from executive_interview where member_id = :memberId",
            "delete from company_research where member_id = :memberId");

    private final MemberRepository memberRepository;
    private final AiUsageChargeRepository aiUsageChargeRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final EntityManager entityManager;

    @Transactional
    public void deleteAccount(Long memberId, String password) {
        // 회원 행을 잠가, 지우는 동안 같은 회원의 다른 요청이 새 기록을 끼워 넣지 못하게 한다
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTHENTICATION_REQUIRED));
        loginAttemptLimiter.recordAttempt(member.getLoginId()); // 비밀번호 확인도 로그인과 같은 횟수 제한을 받는다
        if (!passwordEncoder.matches(password, member.getPasswordHash())) {
            throw new BusinessException(ErrorCode.PASSWORD_MISMATCH);
        }

        for (String deleteStatement : DELETE_STATEMENTS_IN_ORDER) {
            entityManager.createNativeQuery(deleteStatement).setParameter("memberId", memberId).executeUpdate();
        }
        aiUsageChargeRepository.anonymizeByMemberId(memberId);
        memberRepository.delete(member);
        log.info("회원 탈퇴 처리 완료 memberId={}", memberId); // 아이디·닉네임은 로그에 남기지 않는다
    }
}
