package com.interviewcoach.domain.member.application;

import com.interviewcoach.domain.member.domain.MemberRepository;
import com.interviewcoach.global.security.TokenVersionLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** 요청마다 불리므로 회원 전체가 아니라 토큰 버전 숫자 하나만 조회한다 */
@Component
@RequiredArgsConstructor
public class MemberTokenVersionLookup implements TokenVersionLookup {

    private final MemberRepository memberRepository;

    @Override
    public Optional<Integer> currentTokenVersion(Long memberId) {
        return memberRepository.findTokenVersion(memberId);
    }
}
