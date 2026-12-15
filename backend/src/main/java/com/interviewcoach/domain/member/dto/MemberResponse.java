package com.interviewcoach.domain.member.dto;

import com.interviewcoach.domain.member.domain.Member;

/** 화면에 내려 주는 회원 정보. 비밀번호 해시 같은 내부 값은 담지 않는다. */
public record MemberResponse(Long memberId, String loginId, String nickname) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getLoginId(), member.getNickname());
    }
}
