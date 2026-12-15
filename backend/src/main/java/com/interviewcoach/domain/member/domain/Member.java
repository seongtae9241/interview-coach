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

    private Member(String loginId, String passwordHash, String nickname) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
    }

    /** 회원 생성은 이 정적 팩터리로만 한다. 해시는 서비스 계층이 PasswordEncoder 로 만들어 넘긴다 */
    public static Member register(String loginId, String passwordHash, String nickname) {
        return new Member(loginId, passwordHash, nickname);
    }
}
