package com.interviewcoach.domain.member.application;

import com.interviewcoach.domain.member.domain.Member;
import com.interviewcoach.domain.member.domain.MemberRepository;
import com.interviewcoach.domain.member.dto.AuthenticatedMember;
import com.interviewcoach.domain.member.dto.LoginRequest;
import com.interviewcoach.domain.member.dto.MemberResponse;
import com.interviewcoach.domain.member.dto.SignUpRequest;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.ratelimit.LoginAttemptLimiter;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * 회원가입·로그인 처리. 토큰/쿠키 생성은 컨트롤러가 JwtTokenProvider 로 하고, 여기서는 회원 검증만 한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final Clock applicationClock;

    /** 존재하지 않는 아이디로 로그인할 때도 비슷한 시간이 걸리게 하려고 비교에 쓰는 더미 해시 (아이디 존재 여부 추측 방지) */
    private String timingSafeDummyHash;

    @PostConstruct
    void prepareTimingSafeDummyHash() {
        this.timingSafeDummyHash = passwordEncoder.encode("timing-safe-dummy-password");
    }

    @Transactional
    public AuthenticatedMember signUp(SignUpRequest signUpRequest) {
        if (memberRepository.existsByLoginId(signUpRequest.loginId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        String passwordHash = passwordEncoder.encode(signUpRequest.password());
        // agreePrivacy 가 true 인 것은 요청 검증(@AssertTrue)에서 이미 확인했다. 동의 시각을 남겨 둔다
        Member savedMember = memberRepository.save(Member.register(signUpRequest.loginId(), passwordHash, signUpRequest.nickname().strip(),
                LocalDateTime.now(applicationClock)));
        return new AuthenticatedMember(MemberResponse.from(savedMember), savedMember.getTokenVersion());
    }

    /** 아이디가 없든 비밀번호가 틀리든 같은 오류 문장을 돌려준다 (어느 쪽이 틀렸는지 알려 주지 않음) */
    public AuthenticatedMember login(LoginRequest loginRequest) {
        loginAttemptLimiter.recordAttempt(loginRequest.loginId()); // 같은 아이디로 너무 자주 시도하면 비밀번호 확인 전에 거절
        Member foundMember = memberRepository.findByLoginId(loginRequest.loginId()).orElse(null);
        String hashToCompare = foundMember == null ? timingSafeDummyHash : foundMember.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(loginRequest.password(), hashToCompare);
        if (foundMember == null || !passwordMatches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return new AuthenticatedMember(MemberResponse.from(foundMember), foundMember.getTokenVersion());
    }

    /** 로그아웃: 이 회원에게 발급된 모든 토큰을 무효로 만든다 (다른 기기에 남은 쿠키도 함께 끊긴다) */
    @Transactional
    public void revokeAllTokens(Long memberId) {
        memberRepository.findById(memberId).ifPresent(Member::revokeAllTokens);
    }

    public MemberResponse findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .map(MemberResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTHENTICATION_REQUIRED));
    }
}
