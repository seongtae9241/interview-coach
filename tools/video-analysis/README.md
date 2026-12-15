# 면접 영상 수집·분석 도구

현직자 면접 영상 46개에서 "요즘 면접이 실제로 어떻게 진행되는지"를 뽑아 질문 은행에 반영하기 위한 도구입니다.
**수집(extraction)과 분석(analysis)을 분리**해서, 확인한 원문이 있는 내용만 분석에 씁니다.

```
videos.tsv                 대상 영상 목록 (ID, 제목 | 채널)
collect.py                 수집기: 영상별로 자막 → STT → Gemini 순서로 시도하고 진단을 남김
extraction/<id>/
  diagnosis.json           영상별 진단 (시도한 방법, 실패 원인, 최종 데이터 종류) — 커밋함
  metadata.json            제목·채널·설명·챕터 — 커밋함
  transcript.txt           받아쓰기 원문 — 타인 저작물이라 .gitignore (로컬에만)
extraction/_summary.tsv    전체 요약표
extraction/_manual_verification.tsv  제목 대조가 애매했던 영상을 사람이 내용으로 확인한 기록
analysis/<id>.md           영상별 분석 (면접 진행 방식, 실제 나온 질문, 좋은/나쁜 답변)
analysis/_all_questions.json  영상에서 실제 나온 질문 모음
analysis/OVERVIEW.md       전체 종합 + 수집 결과 보고
```

## 수집 방법과 순서
| 단계 | 방법 | 비고 |
|---|---|---|
| 1 | yt-dlp 자막(업로더 자막 → 자동 자막), 클라이언트 4종 순서로 시도 | 클라우드 서버 IP 는 YouTube 봇 확인(CAPTCHA)으로 차단됨 → 내 PC 에서 실행 |
| 2 | `--stt`: 음성만 받아 faster-whisper 로 받아쓰기 | 1단계와 같은 이유로 내 PC 에서 |
| 3 | `--gemini`: Gemini API 에 YouTube URL 을 그대로 넘겨 구글 서버가 영상을 보고 받아 적음 | 클라우드에서도 동작 (이번 수집의 주 경로) |
| 4 | 메타데이터(설명·챕터)는 항상 저장 | 원문이 없으면 "제목만 확보"로 표시하고 분석하지 않음 |

실패 원인은 `BOT_CHECK_IP_BLOCK / AGE_RESTRICTED / GEO_BLOCKED / AUTH_REQUIRED / VIDEO_UNAVAILABLE / NO_SUBTITLES / GEMINI_*` 등으로 구분해 기록합니다.
CAPTCHA 자동 우회 같은 접근 제한 무력화는 하지 않습니다.

## 실행
```bash
# 클라우드/서버 (YouTube 직접 접근이 막힌 곳): Gemini 만
GEMINI_API_KEY=... python tools/video-analysis/collect.py --skip-subtitles --gemini --workers 2

# 내 PC: 자막 → (없으면) 음성 받아쓰기, 로그인된 브라우저 세션 사용 가능 (쿠키는 파일로 저장하지 않음)
pip install -U yt-dlp faster-whisper
python tools/video-analysis/collect.py --cookies-from-browser chrome --stt

# 실패한 것만 다시
python tools/video-analysis/collect.py --skip-subtitles --gemini --only-failed
```
이미 받아 둔 영상은 다시 받지 않습니다(캐시). `--force` 로 무시할 수 있습니다.

## 검증 원칙
- Gemini 에게 영상 제목을 먼저 적게 하고 실제 제목과 대조합니다. Gemini 는 메타데이터가 아닌 내용으로 제목을 지어 적는 경우가 많아
  불일치가 나면 버리지 않고 "검증 필요"로 저장한 뒤, 사람이 내용(화자 자기소개·주제)으로 확인했습니다 (`_manual_verification.tsv`).
- 원문을 확보하지 못한 영상은 제목만으로 분석하지 않습니다.
