package com.interviewcoach.domain.member.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 회원. 비밀번호 원문은 어디에도 저장하지 않고 BCrypt 해시만 가진다.
 */
@Getter
@Entity
@Table(name = "member")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 로그인 아이디 (영문 소문자·숫자, 중복 불가) */
    @Column(name = "login_id", nullable = false, unique = true, length = 30)
    private String loginId;

    /** BCrypt 해시된 비밀번호 */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** 화면에 보여 줄 이름. 면접관이 "○○님" 하고 부를 때 쓴다 */
    @Column(nullable = false, length = 30)
    private String nickname;

    /**
     * 로그인 토큰 버전. 토큰에 이 값을 함께 넣어 두고, 요청마다 DB 값과 같은지 본다.
     * 로그아웃하면 값을 올려서, 그 전에 발급된 토큰(쿠키가 유출됐더라도)을 모든 기기에서 즉시 무효로 만든다.
     */
    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    /** 개인정보 처리·국외 이전(AI 분석) 안내에 동의한 시각 */
    @Column(name = "privacy_agreed_at")
    private LocalDateTime privacyAgreedAt;

    private Member(String loginId, String passwordHash, String nickname, LocalDateTime privacyAgreedAt) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
        this.privacyAgreedAt = privacyAgreedAt;
    }

    /** 회원 생성은 이 정적 팩터리로만 한다. 해시는 서비스 계층이 PasswordEncoder 로 만들어 넘긴다 */
    public static Member register(String loginId, String passwordHash, String nickname, LocalDateTime privacyAgreedAt) {
        return new Member(loginId, passwordHash, nickname, privacyAgreedAt);
    }

    /** 지금까지 발급된 로그인 토큰을 모두 무효로 만든다 */
    public void revokeAllTokens() {
        this.tokenVersion++;
    }
}
