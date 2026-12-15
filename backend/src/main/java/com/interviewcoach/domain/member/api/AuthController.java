package com.interviewcoach.domain.member.api;

import com.interviewcoach.domain.member.application.AuthService;
import com.interviewcoach.domain.member.dto.LoginRequest;
import com.interviewcoach.domain.member.dto.MemberResponse;
import com.interviewcoach.domain.member.dto.SignUpRequest;
import com.interviewcoach.global.security.JwtTokenProvider;
import com.interviewcoach.global.security.LoginMember;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 인증 API.
 * <pre>
 * GET  /api/auth/csrf    : CSRF 쿠키 발급용 (SPA 첫 진입 시 호출)
 * POST /api/auth/signup  : 가입 후 바로 로그인 쿠키 발급
 * POST /api/auth/login   : 로그인 쿠키 발급
 * POST /api/auth/logout  : 로그인 쿠키 삭제
 * GET  /api/auth/me      : 현재 로그인 회원
 * </pre>
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    /** 응답 본문은 의미 없다. 이 요청을 거치며 CsrfCookieFilter 가 XSRF-TOKEN 쿠키를 내려 준다 */
    @GetMapping("/csrf")
    public Map<String, String> issueCsrfCookie() {
        return Map.of("status", "ok");
    }

    @PostMapping("/signup")
    public ResponseEntity<MemberResponse> signUp(@Valid @RequestBody SignUpRequest signUpRequest) {
        MemberResponse signedUpMember = authService.signUp(signUpRequest);
        return responseWithLoginCookie(signedUpMember);
    }

    @PostMapping("/login")
    public ResponseEntity<MemberResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        MemberResponse loggedInMember = authService.login(loginRequest);
        return responseWithLoginCookie(loggedInMember);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, jwtTokenProvider.createLogoutCookie().toString())
                .build();
    }

    @GetMapping("/me")
    public MemberResponse me(@AuthenticationPrincipal LoginMember loginMember) {
        return authService.findMember(loginMember.memberId());
    }

    private ResponseEntity<MemberResponse> responseWithLoginCookie(MemberResponse member) {
        String accessToken = jwtTokenProvider.issueAccessToken(member.memberId(), member.nickname());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtTokenProvider.createLoginCookie(accessToken).toString())
                .body(member);
    }
}
