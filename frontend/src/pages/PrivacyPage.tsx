import { Link } from 'react-router-dom'

/**
 * 개인정보 처리방침. 로그인 없이 볼 수 있어야 하므로(가입 전 동의) 공통 레이아웃 밖에 둔다.
 * 실제로 저장·전송하는 항목과 코드가 어긋나지 않게, 백엔드를 바꾸면 이 문서도 같이 고친다.
 */
export function PrivacyPage() {
  return (
    <main className="page privacy-page">
      <p><Link to="/">← 면접 코치로 돌아가기</Link></p>
      <h1>개인정보 처리방침</h1>
      <p className="muted small">시행일: 2026년 12월 16일</p>

      <section className="card">
        <h2>1. 처리하는 개인정보</h2>
        <ul>
          <li><strong>회원 정보</strong>: 아이디, 닉네임, 비밀번호(복호화할 수 없는 BCrypt 해시로만 저장), 가입·동의 시각</li>
          <li><strong>학습 기록</strong>: 면접 답변, 객관식 선택, 점수, 복습 일정, AI 첨삭 결과, 학습 계획</li>
          <li><strong>회사 분석 입력</strong>: 회사 이름, 직무, 붙여 넣은 채용 공고, 직접 적은 경험</li>
          <li><strong>AI 사용 기록</strong>: 기능별 사용 토큰 수와 비용 (계정별 사용 한도 계산용)</li>
          <li><strong>접속 IP</strong>: 로그인 무차별 대입을 막는 요청 횟수 제한에만 쓰고, 서버 메모리에 잠시 두었다가 지웁니다(DB에 저장하지 않음).</li>
        </ul>
        <p className="muted small">이메일, 전화번호, 실명은 받지 않습니다.</p>
      </section>

      <section className="card">
        <h2>2. 이용 목적</h2>
        <p>모의 면접 진행, 답변 채점과 AI 첨삭, 약점 분석과 학습 계획, 회사 분석, 계정 보호와 AI 비용 한도 관리에만 씁니다. 광고나 마케팅에는 쓰지 않습니다.</p>
      </section>

      <section className="card">
        <h2>3. 보관과 파기</h2>
        <p>
          회원 탈퇴(<Link to="/account">내 계정</Link> 화면)를 하면 회원 정보와 학습 기록, 회사 분석 입력을 즉시 삭제합니다.
          AI 사용 기록은 회원 표시를 지운 익명 통계(토큰 수·비용)로만 남겨 서비스 전체 비용 관리에 씁니다.
        </p>
      </section>

      <section className="card">
        <h2>4. 국외 이전 (AI 분석)</h2>
        <ul>
          <li><strong>받는 곳</strong>: Anthropic, PBC (미국) — Claude API</li>
          <li><strong>보내는 항목</strong>: AI 첨삭 요청 시 질문과 내 답변, 학습 계획 요청 시 분야별 통계와 점수가 낮은 답변 일부, 회사 분석 요청 시 회사 이름·직무·채용 공고·경험 글</li>
          <li><strong>보내는 때와 방법</strong>: 사용자가 해당 기능을 요청할 때마다 암호화된 통신(HTTPS)으로 전송</li>
          <li><strong>이용 목적과 보관</strong>: 요청한 분석 결과를 만드는 데만 쓰이며, Anthropic 상용 API 약관에 따라 처리됩니다.</li>
        </ul>
        <p className="muted small">보내기 전에 이메일·전화번호·주민등록번호·카드번호처럼 보이는 값은 자동으로 가립니다. 그래도 답변에 다른 사람의 개인정보를 적지 않도록 주의해 주세요. AI 기능을 쓰지 않으면 아무것도 전송되지 않습니다.</p>
      </section>

      <section className="card">
        <h2>5. 처리 위탁</h2>
        <ul>
          <li>Render — 서버 운영</li>
          <li>Neon — 데이터베이스 저장</li>
        </ul>
        <p className="muted small">두 서비스의 데이터센터는 해외에 있을 수 있습니다.</p>
      </section>

      <section className="card">
        <h2>6. 쿠키</h2>
        <ul>
          <li><code>IC_SESSION</code>: 로그인 유지. 자바스크립트가 읽을 수 없는 HttpOnly 쿠키이며, 로그아웃하면 모든 기기에서 무효가 됩니다.</li>
          <li><code>XSRF-TOKEN</code>: 다른 사이트가 내 계정으로 요청을 보내는 것(CSRF)을 막는 값</li>
        </ul>
        <p className="muted small">광고·추적 쿠키와 외부 분석 도구는 쓰지 않습니다.</p>
      </section>

      <section className="card">
        <h2>7. 안전하게 지키는 방법</h2>
        <ul>
          <li>모든 통신 HTTPS 암호화, 비밀번호 해시 저장</li>
          <li>로그인 시도 횟수 제한(아이디·IP 기준), 로그아웃·탈퇴 시 기존 로그인 토큰 즉시 무효화</li>
          <li>다른 회원의 기록은 조회되지 않도록 모든 조회를 로그인한 회원 기준으로 제한</li>
          <li>개인 기록이 담긴 응답은 브라우저 캐시에 남기지 않음</li>
          <li>AI API 키는 서버 환경변수에만 두고 화면·저장소에 노출하지 않음</li>
        </ul>
      </section>

      <section className="card">
        <h2>8. 이용자의 권리와 문의</h2>
        <p>
          내 기록은 앱에서 언제든 볼 수 있고, 탈퇴로 모두 삭제할 수 있습니다.
          그 밖의 문의는 <a href="https://github.com/seongtae9241/interview-coach/issues" target="_blank" rel="noopener noreferrer">GitHub 저장소 이슈</a>로 남겨 주세요.
        </p>
      </section>
    </main>
  )
}
