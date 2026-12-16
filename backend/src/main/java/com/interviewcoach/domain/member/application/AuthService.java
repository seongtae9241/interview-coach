package com.interviewcoach.domain.member.application;

import com.interviewcoach.domain.member.domain.Member;
import com.interviewcoach.domain.member.domain.MemberRepository;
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

    /** 존재하지 않는 아이디로 로그인할 때도 비슷한 시간이 걸리게 하려고 비교에 쓰는 더미 해시 (아이디 존재 여부 추측 방지) */
    private String timingSafeDummyHash;

    @PostConstruct
    void prepareTimingSafeDummyHash() {
        this.timingSafeDummyHash = passwordEncoder.encode("timing-safe-dummy-password");
    }

    @Transactional
    public MemberResponse signUp(SignUpRequest signUpRequest) {
        if (memberRepository.existsByLoginId(signUpRequest.loginId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        String passwordHash = passwordEncoder.encode(signUpRequest.password());
        Member savedMember = memberRepository.save(Member.register(signUpRequest.loginId(), passwordHash, signUpRequest.nickname().strip()));
        return MemberResponse.from(savedMember);
    }

    /** 아이디가 없든 비밀번호가 틀리든 같은 오류 문장을 돌려준다 (어느 쪽이 틀렸는지 알려 주지 않음) */
    public MemberResponse login(LoginRequest loginRequest) {
        loginAttemptLimiter.recordAttempt(loginRequest.loginId()); // 같은 아이디로 너무 자주 시도하면 비밀번호 확인 전에 거절
        Member foundMember = memberRepository.findByLoginId(loginRequest.loginId()).orElse(null);
        String hashToCompare = foundMember == null ? timingSafeDummyHash : foundMember.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(loginRequest.password(), hashToCompare);
        if (foundMember == null || !passwordMatches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return MemberResponse.from(foundMember);
    }

    public MemberResponse findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .map(MemberResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTHENTICATION_REQUIRED));
    }
}
