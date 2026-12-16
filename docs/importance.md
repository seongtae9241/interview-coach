# 질문 중요도는 어떻게 정했나

## 무엇을 쟀나
실제 면접에서 어떤 질문이 몇 번 나왔는지 집계한 공개 통계는 없다.
대신 **공개된 기술면접 질문 모음 27곳(GitHub 저장소) 중 몇 곳에 같은 질문이 실렸는지**를 셌다.
현직자 해설 모음, 취준생이 실제로 받은 질문 모음, CS 면접 스터디 자료처럼 "면접에 나온다"고 판단해 모은 자료들이다.

- 같은 핵심 개념을 묻는 질문만 센다. 말이 달라도 묻는 것이 같으면 센다.
  - "프로세스와 스레드의 차이" = "Process vs Thread"
- 상위 주제만 같으면 세지 않는다.
  - "TCP와 UDP 차이"는 "3-way handshake"로 세지 않는다.
- 한 저장소 안에서 여러 번 나와도 1곳으로 센다.
- 문항별로 실린 저장소 목록은 시드 JSON 의 `frequencySources` 에 남겨 두었다. 질문 은행 화면에서도 링크로 볼 수 있다.

## 등장 횟수 → 중요도
| 등장 | 중요도 | 근거 표시 |
|---|---|---|
| 5곳 이상 | 3 단골 | PUBLIC_SOURCES |
| 2~4곳 | 2 자주 | PUBLIC_SOURCES |
| 0~1곳, 자료가 충분한 분야 | 1 가끔 | PUBLIC_SOURCES |
| 0~1곳, 자료가 부족한 분야 | AI 추정값, 단 최대 2 | AI_ESTIMATE |

"자료가 충분한 분야"는 그 분야 문항의 60% 이상이 한 곳 이상에 실린 분야다.
네트워크, 자료구조, 운영체제, 자바스크립트, 리액트, 자바, 인성·경험, OOP·설계, 데이터베이스가 여기에 든다.

나머지 분야는 공개 모음들이 거의 다루지 않는다.
Spring, JPA, 인프라, TypeScript, 보안, 웹, AI 활용, 프로젝트, 알고리즘 실전 문제가 그렇다.
이런 분야에서 0곳은 "면접에 잘 안 나온다"가 아니라 "자료가 없다"는 뜻이라, AI 추정값을 쓰고 화면에 "AI 추정"이라고 표시한다.
근거 없이 단골로 올리지 않도록 최대 2(자주)로 묶었다.

## 한계
- 질문 모음에 실린 횟수는 실제 면접 출제 빈도를 대신하는 값이다. 질문 모음은 CS 기초에 치우쳐 있다.
- 매칭은 사람이 아닌 AI 가 기준에 따라 판단했다. 경계에 있는 판단(예: "쿠키와 세션" 질문을 HttpSession 문항에 셈)이 있다.
- 조사 시점: 2026-12-16. 저장소는 그 시점의 기본 브랜치를 기준으로 했다.

## 살펴본 저장소 (27곳)
4z7l/tech_interview.zip · BCS-study/basic-computer-science · JaeYeopHan/Interview_Question_for_Beginner ·
Seogeurim/CS-study · Sh031224/technical-interview · Tedigom/tech-interview · VSFe/Tech-Interview ·
WeareSoft/tech-interview · WooVictory/Ready-For-Tech-Interview · baeharam/Must-Know-About-Frontend ·
boospeak-study/CS-Interview-Study · brave-people/brave-tech-interview · daeuun/backend-interview ·
depromeet/study-for-interview · devSquad-study/2023-CS-Study · gyoogle/tech-interview-for-developer ·
h5bp/Front-end-Developer-Interview-Questions · hyp3rflow/frontend-interview · jobhope/TechnicalNote ·
junh0328/prepare_frontend_interview · kjsu0209/Tech-Interview · ksundong/backend-interview-question ·
pr0gr4m/CS_Interview · prgrms-web-devcourse/BE-Team-R-CS-Study · seyoung755/interview-question ·
sudheerj/javascript-interview-questions · sudheerj/reactjs-interview-questions
