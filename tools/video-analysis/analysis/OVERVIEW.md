# 면접 영상 46개 분석 — 종합 보고

> 수집(extraction)과 분석(analysis)을 분리했다. **원문(받아쓰기)을 실제로 확보한 영상만** 분석했고, 원문이 없는 영상은 제목만으로 분석하지 않았다.

## 1. 수집 결과

| 항목 | 개수 | 비고 |
|---|---|---|
| 대상 영상 | 46 | `videos.tsv` |
| YouTube 자막 성공 | **0** | 클라우드 서버 IP가 YouTube 봇 확인(CAPTCHA)에 막힘 — 우회하지 않음 |
| STT(음성 받아쓰기) 성공 | **0** | 같은 이유로 음성 다운로드 불가 |
| Gemini 받아쓰기 성공 | **45** | Gemini API에 YouTube URL을 넘겨 구글 서버가 영상을 보고 받아 적음 |
| 분석 완료 (`analysis/<id>.md`) | **45** | |
| ├ 내용-제목 일치 확인 | 43 | 제목이 어긋난 15개는 화자 자기소개·주제로 사람이 대조 (`extraction/_manual_verification.tsv`) |
| └ 부분 확인 | 2 (QVI3kIS_Tek, yDWyfDYxYyo) | 아래 표 참고 |
| 영상에서 뽑은 실제 질문 | **245개** | `analysis/_all_questions.json` (카테고리는 `QuestionCategory` enum 이름) |
| 질문 은행 반영 | 전부 | 영상 질문 245개를 모두 질문 은행에 반영: 기존 문항과 같은 질문은 출처·꼬리질문으로 합치고, 새 질문은 새 문항으로 추가. 웹 조사 문항까지 합쳐 질문 은행 310 → 513문항, 이후 웹 조사 2차(HTML·CSS·TypeScript 포함)로 832문항 (각 문항 `source`에 근거 영상·자료 URL) |

### 실패·주의 영상
| 영상 | 상태 | 원인 | 조치 |
|---|---|---|---|
| jyEHJb4K6_k (AI시대 백엔드 면접 필수 질문 3개) | 원문 미확보 → 분석 안 함 | `GEMINI_OVERLOADED`(503)·`GEMINI_HTTP_502` 반복. IP 차단·로그인·연령·지역 제한·자막 없음이 아니라 **Gemini 서버 과부하** | 나중에 `--only-failed`로 다시 실행하거나 내 PC에서 자막/STT 경로로 수집 |
| VE_CDb00bc0 (자바) | 해결 | 1차 수집본이 4분 뒤로 비어 있었음 | `--force`로 재수집해 21분 전체 확보 후 재분석 |
| yDWyfDYxYyo, QVI3kIS_Tek | 부분 확인 | 채널·주제 일부만 제목과 겹침 / 개발자 전용이 아닌 일반 조언 | 분석에 "부분 확인" 표기 |

YouTube 직접 접근(자막·STT)은 초기 시험에서 클라우드 서버 IP가 봇 확인(`BOT_CHECK_IP_BLOCK`)에 막혀, 이후 실행은 `--skip-subtitles`로 이 단계를 건너뛰었다(그래서 영상별 diagnosis.json에는 Gemini 시도만 기록됨). Gemini 경로에서는 로그인 필요·연령 제한·지역 제한으로 막힌 영상이 없었다.

### 원문 품질 메모 (분석에 쓰되 감안할 것)
| 영상 | 메모 |
|---|---|
| 22uVLiktUiU | 44초짜리 쇼츠 |
| 4ZyUAZ6Vrfc | 타임스탬프가 깨져 있음 |
| 8ezFtSphH2w | 중간 공백 구간, 일부 답변이 틀려 보임 → 모범답안으로 쓰기 전 기술 검토 필요 |
| JOwZ9YEAMrY, JDBatJ8Dlgw | 일부 설명이 부정확해 보임(예: ICMP·혼잡 제어) → 기술 검토 필요 |
| xkCeakMCKHc | 정의를 지나치게 단순화 |
| 93JdSHlRYSo | 대부분 브이로그 |
| ArnZhfoHLdM, DGkLJJXA0oE, kP5H1p4ZPnw, zTw-B3LWmzA, hHMwFpw_ows, QVI3kIS_Tek | 개발자 전용이 아닌 일반 면접 조언 |
| Qmp1idg3U4s | PO(기획) 직무 면접 |
| xewrbGUcxyg | 풍자 영상 (반면교사로만 사용) |
| KRHzCs_Yga0 | 책 소개 위주, 내용이 얇고 반복적 |

## 2. 영상들이 공통으로 말하는 "요즘 면접"

1. **꼬리질문이 당락을 가른다.** 정의 → 코드 해석(출력 순서 예측 등) → 실무 판단(성능·기술 선택) 순으로 파고든다. 외운 첫 답보다 "준비 안 한 다음 질문"에서 갈린다.
2. **이력서가 곧 질문지다.** 내 프로젝트의 깊이, 트레이드오프, "왜 그 기술을 골랐나", 장애·성능 문제를 어떻게 확인하고 해결했나를 묻는다.
3. **결론 먼저, 짧게.** 30초~1분 안에 핵심부터 말하고 면접관이 더 묻게 만드는 답이 좋다는 의견이 대다수.
4. **모르면 솔직하게.** 아는 척보다 "모릅니다 + 아는 데까지의 추론 + 어떻게 찾아보겠다"가 낫다.
5. **AI 도구 질문이 새로 등장.** 어떤 AI 도구를 쓰는지, 무엇을 맡기고 무엇을 직접 하는지, AI가 쓴 코드를 어떻게 검증하고 설명할 수 있는지(문제 정의 → 판단 → 검증 → 책임).
6. **상호작용형 형식.** 과제 코드 리뷰, 화이트보드 아키텍처 설계, 조건을 바꿔 다시 묻기(텍스트 챗봇 → 음성 대화라면?).

→ 앱에는 이 내용을 "AI 활용"·"프로젝트·트레이드오프" 카테고리와, 객관식 → 주관식 → 반복 복습 흐름으로 반영했다.

## 3. 필요한 권한·조치
- **Gemini API 키**: 설정 완료(이 세션 환경의 네트워크 시크릿, 헤더 `x-goog-api-key`). 저장소에는 없음.
- **자막/STT 경로를 쓰려면** 클라우드가 아닌 **내 PC**에서 실행해야 한다(가정용 IP는 대개 봇 확인에 안 걸림). 필요하면 로그인된 브라우저 세션을 `--cookies-from-browser`로 쓸 수 있고, 쿠키는 파일로 저장하지 않는다.
- 남의 영상 자막·원문은 저작물이라 `transcript.txt`와 `raw/`는 커밋하지 않는다(.gitignore). 커밋하는 것은 진단·메타데이터·우리가 쓴 분석뿐이다.
- CAPTCHA 자동 우회 등 접근 제한 무력화는 사용하지 않았다.

## 4. 도구와 실행 방법
[README.md](../README.md) 참고. 요약:
```bash
# 서버/클라우드: Gemini 만 (YouTube 직접 접근이 막힌 곳)
GEMINI_API_KEY=... python tools/video-analysis/collect.py --skip-subtitles --gemini
# 실패한 영상만 다시
python tools/video-analysis/collect.py --skip-subtitles --gemini --only-failed
# 내 PC: 자막 → 없으면 음성 받아쓰기
python tools/video-analysis/collect.py --cookies-from-browser chrome --stt
```
- 동시 처리 수(`--workers`, 기본 1)와 요청 간격(`--min/max-interval`)으로 요청량 제한, 429/503은 백오프 재시도.
- 이미 성공한 영상은 다시 받지 않음(캐시), `--force`로 무시.
- 영상별 결과: `extraction/<id>/diagnosis.json` (시도한 방법·실패 원인), 전체 요약 `extraction/_summary.tsv`.
