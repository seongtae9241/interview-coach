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
- `merge_official.py <ext_official_user.json> <sources.json>`: 공식 원문 확인 자료의 출처를 출처 목록에 합침
- `update_framework_md.py <framework.json> <INTERVIEW_EVALUATION_FRAMEWORK.md>`: 근거·행동 수준 참고·채점 원칙 부분을 다시 씀
- `build_kb.py`: 질문 데이터베이스와 출처 목록 생성

## 출처 확인 수준

- `FULL_TEXT`: 공식 페이지 원문을 직접 열어 확인 (현대차, OPM, Google re:Work, LG, 삼성전자 핵심가치)
- `OFFICIAL_USER_REPORTED`: 사용자가 공식 페이지에서 확인해 전달했고, 이 개발 환경에서는 접근 제한으로 대조하지 못함 (쿠팡, Amazon, Annual Reviews 표, 삼성전자 DX 인재상)
- `SEARCH_SNIPPET`: 검색 결과 요약만 확인 (나머지 대부분)
