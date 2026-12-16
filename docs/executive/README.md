# 임원 면접 시뮬레이션 문서 안내

요청받은 설계 산출물과 이 저장소의 실제 파일을 연결한 표입니다. 앱이 실제로 읽는 데이터는 `backend/src/main/resources/executive/`에 있고, 사람이 읽는 설명은 이 폴더에 있습니다.

| 요청 산출물 | 저장소 위치 | 비고 |
|---|---|---|
| EXECUTIVE_INTERVIEW_RESEARCH.md | `docs/executive/EXECUTIVE_INTERVIEW_RESEARCH.md` | 조사 범위·한계, 영상 요약, 출처별 발견, 상충 내용, 사이트별 조사 기록 |
| INTERVIEW_EVALUATION_FRAMEWORK.md | `docs/executive/INTERVIEW_EVALUATION_FRAMEWORK.md` | 원본 데이터: `executive/framework.json` |
| INTERVIEW_QUESTION_DATABASE.json | `backend/src/main/resources/executive/questions.json` | 질문·의도·좋은 신호·위험 신호·후속 질문·출처 |
| COMPANY_INTERVIEW_PROFILES.json | `backend/src/main/resources/executive/company_profiles.json` | 공식 자료 / 개인 후기 / 추정을 구분해 저장 |
| FOLLOW_UP_QUESTION_RULES.md | `docs/executive/FOLLOW_UP_QUESTION_RULES.md` | 원본 데이터: `executive/follow_up_rules.json` |
| ANSWER_SCORING_GUIDE.md | `docs/executive/ANSWER_SCORING_GUIDE.md` | 점수 계산식과 판정 구간 |
| SOURCE_REGISTRY.json | `backend/src/main/resources/executive/sources.json` | 영상(YT-), 웹·논문(S-) 출처, 분석하지 못한 영상 목록 |
| SIMULATION_DESIGN.md | `docs/executive/SIMULATION_DESIGN.md` | 진행 방식, AI·서버 역할 분담, 비용, 검증 계획 |

## 데이터를 다시 만들 때

`scripts/executive/`의 스크립트는 조사 단계의 중간 결과(JSON)를 입력으로 받습니다. 그 중간 결과에는 자막·검색 결과 원문이 섞여 있어 저장소에 넣지 않았습니다. 스크립트는 재현 방법을 남기는 용도입니다.

- `build_profiles.py <조사 폴더> <출력 json>`: 회사 프로필 생성
- `build_research_md.py <조사 폴더> <출력 md>`: 조사 보고서 생성
