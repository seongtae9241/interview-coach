# 임원 면접 조사 보고서 (EXECUTIVE_INTERVIEW_RESEARCH)

> 이 문서는 `scripts/`의 생성 스크립트로 조사 결과 JSON에서 만들었습니다. 원문 자막·기사 본문은 저작권 때문에 저장소에 넣지 않았고, 출처 URL·시점·짧은 요약만 남겼습니다. 질문 DB(`questions.json`)와 출처 목록(`sources.json`)은 `backend/src/main/resources/executive/`에 있습니다.

## 1. 조사 범위와 한계 (먼저 읽어 주세요)

- **유튜브 영상**: 받은 링크 70개(중복 1개 제외) 중 **70개**를 자동 생성 자막으로 분석했습니다. 처음 시도 때 YouTube 봇 확인 화면으로 막혔던 8개 중 8개는 2026-12-16 다시 시도해 같은 방식(로그인·쿠키·우회 없음)으로 자막을 받았습니다. 분석하지 못한 영상은 없습니다.
- 영상 분석은 **자막(말)만** 근거입니다. 표정·자세 같은 비언어 요소는 화면을 본 것이 아니라 화자가 말로 언급한 내용만 기록했습니다.
- **웹 자료**: 출처 351건. 접근 수준 분포: SEARCH_SNIPPET 335건, FULL_TEXT 7건, OFFICIAL_USER_REPORTED 6건, NOT_ACCESSIBLE 3건.
- 이 세션의 네트워크 허용 목록 때문에 대부분 사이트의 본문(WebFetch)을 열 수 없었고, 공유 검색 한도(약 200회)도 소진했습니다. 따라서 웹 자료는 거의 모두 **검색 결과 스니펫 수준**이며 원문 대조가 필요합니다.
- 로그인·유료·접근 통제가 걸린 자료(블라인드 댓글, 잡플래닛 프리미엄 후기, 유료 논문 등)는 열지 않았습니다. 대신 공개 스니펫·공식 자료·다른 출처로 보완했고, 못 채운 부분은 아래 '추가 조사 필요'에 남겼습니다.
- **공식 원문 추가 확인 (2026-12-16)**: 사용자가 공식 페이지를 직접 열어 Hyundai Way, 쿠팡·Amazon 리더십 원칙, Sackett 외(2022) 비교표, OPM 구조화 면접·리더십 숙련도, Google re:Work 가이드, LG Way·LG전자 인재상, 삼성전자 핵심가치·인재상을 확인해 전달했습니다. 출처 ID는 `S-off-`로 시작하고 접근 수준은 `OFFICIAL_USER_REPORTED`입니다. 그 뒤 해당 사이트를 허용한 별도 세션에서 원문을 직접 열어 대조했습니다. 현대차 Hyundai Way, OPM 구조화 면접·리더십 숙련도(PDF), Google re:Work, LG Way·LG전자 인재상, 삼성전자 핵심가치는 **원문과 일치**합니다(접근 수준 `FULL_TEXT`). 쿠팡·Annual Reviews는 Cloudflare 확인 화면, Amazon은 다른 도메인으로 이동해 열지 못했고 우회하지 않았습니다. 이 셋과 삼성전자 DX 인재상(주소 미전달)은 **사용자 확인만** 된 상태입니다(`OFFICIAL_USER_REPORTED`).
- 개인 후기는 한 사람의 경험입니다. 회사 전체 방식으로 일반화하지 않았고, 회사 프로필에서는 '개인 후기 종합, 회사 공식 방식 아님'으로 표시했습니다.

## 2. 영상 분석 요약

유용도 분포: MEDIUM 39개, HIGH 24개, LOW 7개

| 영상 ID | 제목 | 채널 | 유용도 | 질문 수 | 주장 수 |
|---|---|---|---|---|---|
| YT-hgq-OisYunk | 경력직 면접, 실무면접은 일, 임원면접은 왜?를 본다. | 이직현 | HIGH | 5 | 7 |
| YT-L4wrI9kUcHA | 임원면접에서 합격과 탈락을 가르는 의외의 작은 차이 2가지 | 취커리 / 면접관에게 배우는 합격의  | HIGH | 0 | 6 |
| YT-eR1c6ALP_xM | 임원면접 전에 꼭 시청하세요 / 면접잘보는법 | 취업 비밀노트 : 1:1 취업 PT | HIGH | 6 | 7 |
| YT-ZdROazcuKCw | 모르면 탈락하는 임원면접 준비법 3가지 (제약 영업 임원 면접 탈락자 사연 및 자주나오는 질문 모음) | 탑취남 (탑티어취업) | HIGH | 13 | 8 |
| YT-i6F5-w8yRuk | 임원면접에서 좋은 말인 줄 착각하는 대표 문장 5가지_머리속에서 지우세요 | 면접과 합격 TV(임원면접 전문 채널 | HIGH | 4 | 6 |
| YT-kP5H1p4ZPnw | "수천명 면접보고 깨달았습니다." 뭘 해도 잘 되는 사람들의 공통점 '3가지' (장동철 작가 1부) | 지식인사이드 | HIGH | 3 | 8 |
| YT-zgMNy0X9FU8 | 임원면접, 실력이 아니라 이걸 봅니다 | 이직의 정석 | HIGH | 3 | 7 |
| YT-XGHDx7zBnUE | 최종합격 전 마지막 관문 '임원면접' - 실제 임원의 피드백 미리 듣고, 면접 최종 점검! [최종면접 EP. | 앤드 스튜디오 - AND STUDIO | HIGH | 6 | 4 |
| YT-biZxYw_R-1k | 면접관도 인정한 실제 합격자들의 면접 모범답변 모음.Zip 근데 이제 댓글을 곁들인..(면접 보기 전 시청필 | 취업사이다 | HIGH | 8 | 4 |
| YT-_BHnk4WLgeQ | 임원면접은 3초만에 당락을 결정짓는다? 제대로 알자! | 앤드 스튜디오 - AND STUDIO | HIGH | 1 | 6 |
| YT-djmIhNIOfFA | How Do Executives View Job Applicants? | 면접왕 이형 | HIGH | 10 | 4 |
| YT-nNZltIpzKxc | 최종 임원 면접 공략의 진실과 7가지 공략 포인트 | 취업전략:통념을 파괴하는 합격자의 관 | HIGH | 8 | 13 |
| YT-0p2JoRZv_6o | 임원면접 준비하는 게 힘들었던 취준생들, 이 영상 보면 최종면접 준비 끝! | 취커리 / 면접관에게 배우는 합격의  | HIGH | 4 | 5 |
| YT-VMD2QszeNZM | How to Ace Your Executive Interview / A Must-Watch for All E | 리얼버프 | HIGH | 8 | 9 |
| YT-2ncLoye6LxQ | [Failed Executive Interview] "I answered well, so why didn't | 이직현 | HIGH | 4 | 6 |
| YT-pShOBacod-E | 실무 면접 1등으로 붙고도 임원 면접에서 탈락하는 사람들의 치명적 착각 | 리얼버프 | HIGH | 0 | 8 |
| YT-OYihc7_4j5A | 전 대기업 임원이 면접에서 가장 많이 탈락시킨 유형은? | 앤드 스튜디오 - AND STUDIO | HIGH | 1 | 8 |
| YT-BFqMoJ-Wpyg | 컴투스 이사님 등판💥 임원면접에서 탈락하는 지원자들의 특징은❓ㅣ이사짐센터 EP2. 임원면접 | 웰컴투스 | HIGH | 1 | 6 |
| YT-DGkLJJXA0oE | 임원면접 최종면접의 모든 것 / 임원이 뽑고 싶은 사람 | 면접왕 이형 | HIGH | 2 | 13 |
| YT-_5It2jeqs9c | 임원면접, 진정성·간절함을 증명하는 최고의 방법｜신입·경력 공통 | 면접과 합격 TV(임원면접 전문 채널 | HIGH | 5 | 8 |
| YT-01-9mdUyKaQ | Will I pass the final interview if I do this? A mock 'execut | 앤드 스튜디오 - AND STUDIO | HIGH | 4 | 5 |
| YT-Bbn9MK8SzJU | 합격 지원동기 실제 예시와 이게 안 될 때의 대처방법. 말빨로 승부보려하지 마시고 이렇게 하세요 (임원면접) | 취업전략:통념을 파괴하는 합격자의 관 | HIGH | 5 | 7 |
| YT-2_9U66aHwOY | 임원면접, 이런 사람은 절대 안 뽑습니다! 임원이 가장 경계하는 채용 리스크 4가지_신입 경력 공통 | 면접과 합격 TV(임원면접 전문 채널 | HIGH | 6 | 6 |
| YT-PGDo-4Ca2jY | 살면서 가장 힘들었던 경험 / 질문 의도 / 면접 답변 방법 | 면접왕 이형 | HIGH | 2 | 6 |
| YT-1BJQYM6gRNs | 지원동기 하나로 면접관의 태도를 바꾼 지원자 | 면접왕 이형 | LOW | 7 | 5 |
| YT-PtDyardvA6c | ★안들으면 진짜 손해★ (전) 고입 입학담당관 다지쌤이 말해주는 면접 필승 비법🌸 | 이다지do | LOW | 0 | 7 |
| YT-A8phKfQD5Aw | 대기업 임원이 면접에서 가장 많이 탈락시킨 유형? (임원면접은 감이야?...) | 면접중대장 | LOW | 0 | 4 |
| YT-EXHKTNKMAnc | [면접] 삼성전자 임원면접, 전 인사 그룹장님과 함께 파해쳐보자!ㅣ입사 준비사항은? 임원면접에서 확인하는 것 | 내일부터 출근 | LOW | 1 | 5 |
| YT-CnPtK56VHWk | 합격률 90%상승! 임원면접 이 영상으로 종결합니다~ 제발 이것만 보여주고 오세요 | 면접중대장 | LOW | 0 | 4 |
| YT-QGozY5RCBe4 | 현직 인사팀 임원이 말하는 면접 1분자기소개에서 결국 중요한 것 | 앤드 스튜디오 - AND STUDIO | LOW | 1 | 5 |
| YT-Jrrcs_AvDiU | 면접관 앞에서 떨지 않고 말 잘하는 방법, 이렇게 하세요!#유퀴즈온더블럭 / YOU QUIZ ON THE B | 유 퀴즈 온 더 튜브 | LOW | 0 | 3 |
| YT-QncuTF69v-Y | Behavioral/Job-Specific/Staff/Executive Interviews_URGENT) R | 강민혁 | MEDIUM | 2 | 9 |
| YT-b6vtdhxINIQ | 살 떨리는 실제 임원면접 후기 공개합니다. | 캐치TV | MEDIUM | 4 | 7 |
| YT-Eh5mLHeoRIM | 임원면접과 실무진 면접은 다르다! 최종면접에 임하는 3가지 자세! 최종면접에서 계속 불합격 한다면 반드시 이 | 면접중대장 | MEDIUM | 0 | 6 |
| YT-758M4eeGKE4 | If you have an executive interview tomorrow, here are the in | 앤드 스튜디오 - AND STUDIO | MEDIUM | 1 | 6 |
| YT-jbwIInbCepM | "그 답변 했던 사람 누구지?" 임원이 찾게 만든 면접 답변 잘 말하는 법 (현직자의 스킬) | 취업전략:통념을 파괴하는 합격자의 관 | MEDIUM | 3 | 6 |
| YT-B8l6QODW6CM | 합격자의 면접법 '직무역량부터 임원면접까지' (부제: AI시대가 도래해도 변하지 않는 가치) 🎬취준공감Ep. | 옴스잡스 | MEDIUM | 7 | 7 |
| YT-63-l-Ss_GAg | 우리 회사 지원한 이유는? 임원면접관이 좋아하고 합격시키고 싶은 답변 | 면접과 합격 TV(임원면접 전문 채널 | MEDIUM | 2 | 7 |
| YT-khXLQC3xr_w | 면접관이 솔직하게 알려주는 면접 유형별로 진짜 조심해야 하는 것 | 면접왕 이형 | MEDIUM | 0 | 8 |
| YT-J6JnDH6jm8c | How to pass your executive interview 100%, though you won't  | 채(용자) 지(원자) 현(직자) /  | MEDIUM | 2 | 5 |
| YT-YEWLnlCK3_Q | 최종면접 합격! 7분만 딱 집중해보세요🔥(뇌정지 오는 인성질문 뿌시기 ep.1) | 면접의고수 | MEDIUM | 5 | 3 |
| YT-0zxxKqGuzzQ | 면접 결과의 진실. 언제 결정되고 왜 늦게 나올까? 면접장에서 바로 당락이 결정되지 않는 진짜 이유 | 취업전략:통념을 파괴하는 합격자의 관 | MEDIUM | 0 | 7 |
| YT-9pbiZz4Ghso | 임원면접 1분 자기소개 준비법 면접 전에 꼭 이해하고 가세요! | 내일부터 출근 | MEDIUM | 1 | 4 |
| YT-Pl-WgKXZawM | 임원면접 반드시 바꿔야 될 3가지👌 | 옴스잡스 | MEDIUM | 4 | 6 |
| YT-pLqt50XEupc | 임원면접에서 꼭 필요한 마인드셋 3가지 | 안정영(안컴_끝장취업) | MEDIUM | 5 | 7 |
| YT-gHFnaYTdGeA | 최종면접 준비 이렇게 했더니 10트만에 합격 / 임원면접에 꼭 준비해야 할 질문 5가지 | 공대생현직자 잡앤유 / 자동차산업 멘 | MEDIUM | 7 | 5 |
| YT-ArnZhfoHLdM | 경력 면접에서 꼭 나오는 질문 3가지 준비하고 가세요!! | 내일부터 출근 | MEDIUM | 4 | 5 |
| YT-zTw-B3LWmzA | 경력직 면접 준비, 이 영상 하나로 끝냅니다. | 이직의 정석 | MEDIUM | 6 | 11 |
| YT-qrjObG_CzH8 | 최종/임원면접에서 가장 많이 출제되는 핵심 질문 및 답변 시 주의사항(2)_팀웍의중요성 | 강민혁 | MEDIUM | 1 | 4 |
| YT-sd_HrTBfk-4 | 인성면접 필수질문 37개 | 공준생 | MEDIUM | 31 | 5 |
| YT-isMS3pItkUQ | 임원에게 물어보고 싶었던 질문과 부사장님이 임원면접 시 가장 먼저 체크하는 것까지!🧐 | 내일부터 출근 | MEDIUM | 2 | 4 |
| YT-gS97xAnUrSU | 📌21 Q&A (Perfect Coverage of Essential Executive/Behavioral/ | 옴스잡스 | MEDIUM | 19 | 6 |
| YT-NAmsCeUp1Os | A Recruiter's Answer: "Should My Executive Interview Self-In | 면접왕 이형 | MEDIUM | 1 | 6 |
| YT-mRJjktMIe6E | 임원면접 질문, 꼭 연습!!! 한번 남은 절호의 찬스입니다(1차 면접 포함) | 내일부터 출근 | MEDIUM | 10 | 2 |
| YT-1xViEyUDPjQ | 경력 면접 단 한번에 성공하려면 - 임원면접관이 알려주는 면접 합격공식! | 유세미의 직장수업 | MEDIUM | 4 | 9 |
| YT-NtWzijBt6ps | 임원면접, 최종면접의 모든 것 / 이 2가지만 기억하세요 | 면접중대장 | MEDIUM | 0 | 7 |
| YT-ti9bIdOlhbk | 면접에서 쓰면 안되는 금지어?!⛔ 면접에서 답변 생각 안날 때 대처팁 | 취업사이다 | MEDIUM | 2 | 8 |
| YT-h6Q_9G5Al9A | Executive interview tips from a successful candidate at a ma | 앤드 스튜디오 - AND STUDIO | MEDIUM | 3 | 6 |
| YT-3_nsms2aTVM | 직무면접, 임원면접 다른 점ㅣ임원면접에서 자꾸 떨어지는데 이유를 모르겠을 때 | 이미서니 | MEDIUM | 1 | 6 |
| YT-T1tR3xX57iI | Review of an actual executive interview question and how to  | 캐치TV | MEDIUM | 1 | 2 |
| YT-xjTrkOXJpPI | 임원면접의 숨은 원리, 알고보면 쉬운 면접 | 리얼버프 | MEDIUM | 3 | 10 |
| YT-XtC1it2sptk | 임원면접 합격은 초반 이 3개 질문으로 결정된다/합격 눈도장 받는 꿀팁 | 면접과 합격 TV(임원면접 전문 채널 | MEDIUM | 5 | 9 |
| YT-QCHc5At8-R4 | 임원면접 가기전 2가지(합격각) 며칠안남았다면 이대로만해봐~ | 면접중대장 | MEDIUM | 0 | 7 |
| YT-VtQfQ0d7CrQ | 임원면접 전문 채널)합격 시그널이 다 나왔는데 탈락하는 이유 | 면접과 합격 TV(임원면접 전문 채널 | MEDIUM | 8 | 7 |
| YT-23POxxdoclw | 면접 전날 반드시 생각해야 하는 것 / 면접관이 뽑는 지원자, 합격하는 면접 준비 방법 | 캐치TV | MEDIUM | 2 | 9 |
| YT-DObDCV09L9Q | 임원면접, 반드시 고쳐야 할 3가지 / 최종면접에서 떨어지는 이유 | 취업 비밀노트 : 1:1 취업 PT | MEDIUM | 5 | 6 |
| YT-UyNqtomOIyk | 임원면접 들어가기 전에 꼭 보세요. 합격하려면 이건 반드시 준비해야 합니다 | 최합시그널 : 대기업 취업 컨설팅 | MEDIUM | 4 | 5 |
| YT-PG3vRKM6h0A | "17문 17답" 역량면접부터 임원면접까지 한방에 정리👊 | 옴스잡스 | MEDIUM | 16 | 6 |
| YT-ah8hlVN7wyw | ★★임원 등장★★ 제발 ㅇㅇ만은 틀리지 마세요.. 최종면접 전이라면 꼭 봐야할 영상 [면접관 2편]  / 알 | 기아 채용 | MEDIUM | 1 | 9 |
| YT-Km4ZjrsQU4U | 임원면접관이 밝히는, 임원면접 &최종면접 핵심키워드 | 면접왕 이형 | MEDIUM | 3 | 5 |
## 3. 출처 유형별 핵심 발견

### 3.1 학술·구조화 면접 연구

출처 55건 · 발견 53건 (RESEARCH_FINDING 48, EXPERT_OPINION 2, HYPOTHESIS 2, OFFICIAL_FACT 1) · 질문 22건

- [RESEARCH_FINDING] 범위제한 과보정을 바로잡은 Sackett 외(2022) 재분석에서 구조화 면접은 전체 직무성과에 대해 평균 운영타당도가 가장 높은 선발도구(r≈.42)로 나타났다. — 출처 S-sackett2022, S-siop-tip-sackett · 적용 범위: 미국 중심 메타분석, 전체 직무성과 준거. 임원면접 단독 효과가 아님. 원문 표 미열람.
- [RESEARCH_FINDING] Sackett 외는 Schmidt & Hunter(1998) 등 과거 메타분석이 범위제한을 과보정해 타당도를 과대추정했으며, 다수 도구의 평균 타당도가 약 .10~.20 낮아졌다고 보고했다(예: 인지능력 약 .20, 작업표본 .21 하락). — 출처 S-sackett2022, S-sackett2023-focal · 적용 범위: '면접이 성과를 r=.5 이상 예측' 같은 과장 표현을 피하는 근거. 수치 원문 확인 필요.
- [RESEARCH_FINDING] Schmidt & Hunter(1998)는 구조화 면접 .51, 비구조화 면접 .38(2차 자료에 따라 .31로도 표기), GMA+구조화 면접 조합 .63을 보고했으나, 이 수치들은 이후 Sackett 외(2022)에 의해 하향 재추정되었다. — 출처 S-schmidt-hunter1998 · 적용 범위: 구식 수치로 인용 시 주의. 앱 내 설명에 사용하지 말 것을 권장.
- [RESEARCH_FINDING] 2차 자료가 인용한 Sackett 외(2022) 표에 따르면 비구조화 면접의 운영타당도는 약 .19로 구조화 면접(.42)의 절반 이하이다. — 출처 S-sackett2022 · 적용 범위: 2차 인용 수치. 'AI 면접관은 자유 대화가 아니라 구조화된 질문·기준을 따라야 한다'는 설계 근거로만 사용.
- [RESEARCH_FINDING] Campion 외(1997)는 면접 구조를 '심리측정적 속성을 높이기 위한 모든 개선'으로 정의하고, 내용(질문) 표준화와 평가(채점) 표준화 두 차원 아래 15개 구조 요소를 제시했다. — 출처 S-campion1997 · 적용 범위: 요소 목록 전체는 원문 미열람으로 미기재. 질문 표준화+채점 표준화를 모두 갖춰야 한다는 원칙.
- [RESEARCH_FINDING] Chapman & Zweig(2005)는 현장 조사(면접자 812명, 면접관 592명)에서 구조가 질문 일관성·평가 표준화·질문 정교성·라포 형성의 4차원으로 가장 잘 설명되며, 면접관 34% 미만만 공식 교육을 받았고 구조 수준과 무관하게 최고 후보를 알아볼 수 있다고 자신했다고 보고했다. — 출처 S-chapman-zweig2005 · 적용 범위: 면접관의 과신 → AI가 사람 면접관 '감'을 모방하기보다 기준 기반으로 채점해야 하는 근거.
- [RESEARCH_FINDING] Levashina 외(2014) 리뷰는 구조화 면접 내 탐색(probing)·후속질문이 결과에 미치는 영향에 대한 연구가 거의 없어 그 효과가 불분명하다고 정리했다. — 출처 S-levashina2014 · 적용 범위: 후속질문의 타당도 효과는 실증 근거가 약함 → 후속질문 규칙은 '검증 가능한 사실 확인' 중심으로 제한적으로 설계해야 함.
- [RESEARCH_FINDING] Levashina 외(2014)는 1996년 이후 연구를 구조 정의, 구조를 통한 편향 감소, 인상관리, 성격 측정, 상황 vs 과거행동 질문, 평정척도 개발, 탐색/후속질문, 구조에 대한 반응의 8개 주제로 정리하고 12개 명제·19개 연구질문을 제시했다. — 출처 S-levashina2014 · 적용 범위: 구체적 명제 내용은 원문 미열람.
- [RESEARCH_FINDING] Huffcutt 외(2013) 메타분석(125개 계수, N=32,428)에서 패널 면접의 평균 평가자간 신뢰도는 .74로, 서로 다른 면접관이 따로 진행한 면접(.44)보다 상당히 높았다. — 출처 S-huffcutt2013-rel · 적용 범위: 인간 면접 연구. AI에서는 '같은 답변을 여러 평가 관점(패널)으로 독립 채점 후 집계'하는 설계의 간접 근거.
- [RESEARCH_FINDING] Huffcutt 외(2004) 메타분석(54개 연구, N=5,536)에서 고복잡도 직무에서는 상황면접(가상 상황 질문)의 타당도가 낮아졌지만 행동기술면접(과거 경험 질문)은 직무 복잡도의 영향을 받지 않았다. — 출처 S-huffcutt2004-sibdi · 적용 범위: 임원·관리직처럼 복잡한 역할 평가에는 과거행동 질문 비중을 높이는 근거. 개발자 신입 대상 임원면접에도 '과거 경험' 질문이 기본이 되어야 함.
- [RESEARCH_FINDING] 같은 메타분석에서 예측설계 연구는 동시설계 연구보다 평균 타당도가 약 .10 낮았다. — 출처 S-huffcutt2004-sibdi · 적용 범위: 타당도 수치 해석 시 설계 차이 고려.
- [RESEARCH_FINDING] Culbertson 외(2017)는 같은 직무 속성을 재도록 작성된 상황질문과 과거행동질문을 메타분석으로 직접 비교했다; 2차 인용에 따르면 직무성과 예측 평균 타당도는 SI .23, BDI .18이었고 동일 구성개념의 SI-BDI 질문 간 상관은 .40(교정 .47)에 그쳐 두 형식이 상당히 다른 것을 잰다. — 출처 S-culbertson2017 · 적용 범위: 수치 귀속 불확실. 실무 함의: 두 형식은 대체재가 아니므로 핵심 역량은 과거행동 질문+상황질문을 병행 가능.
- … 외 41건 (원본 JSON 참고)

### 3.2 회사별 공식 자료·인재상

출처 76건 · 발견 48건 (OFFICIAL_FACT 29, REVIEW_REPORT 12, EXPERT_OPINION 7) · 질문 29건

- [OFFICIAL_FACT] 삼성의 5대 핵심가치는 인재제일·최고지향·변화선도·정도경영·상생추구이다. — 출처 S-sec-coc · 적용 범위: 삼성전자(그룹 공통 가치). 검색 스니펫 기준.
- [OFFICIAL_FACT] 2026 신년사에서 DS부문(전영현)은 메모리 근원 기술경쟁력 회복·HBM4·파운드리 도약·환경안전 최우선을, DX부문(노태문)은 전 디바이스 AI 통합·AX를 통한 업무방식 혁신·빠른 실행 문화·준법을 강조했다. — 출처 S-newsis-sec-2026, S-sec-newyear-2026 · 적용 범위: 2026년 1월 기준. 부문별로 메시지가 다르므로 지원 부문에 맞춰 사용.
- [REVIEW_REPORT] 취업 플랫폼 정리에 따르면 삼성전자 인재상은 열정·창의혁신·인간미/도덕성이며, 임원면접은 인성·역량·조직 적합성을 평가한다. — 출처 S-jp-sec-talent · 적용 범위: 2차 출처(취업 플랫폼). 공식 채용 페이지 원문은 접근 불가로 미확인.
- [REVIEW_REPORT] 창의성 면접의 존재 여부는 부문·시기별로 후기가 엇갈린다(MX: 직무+임원면접만이라는 후기, DX: 창의·직무·인성 3종이라는 후기, 2026년 3월 Q&A: 창의성 면접 없다는 의견). — 출처 S-comento-sec-creative, S-linkareer-sec-5930958 · 적용 범위: 개인 후기·의견. 시뮬레이션에서는 '임원(인성)면접' 단계만 모델링하고 창의성 면접은 옵션으로.
- [OFFICIAL_FACT] 곽노정 사장은 2026 신년사에서 AI 수요를 '상수'로 보고, SKMS 기반 기술 우위·수익성 중심 경영을 유지하며 '초일류 AI 메모리 기업'(Full Stack AI Memory Creator)으로 도약하자고 했다. — 출처 S-skh-newyear-2026 · 적용 범위: 2026년 1월 기준.
- [OFFICIAL_FACT] SK하이닉스는 SKMS의 VWBE(자발적·의욕적 두뇌활용)를 인재·조직의 핵심 가치로 보며, 직급·역할에 안주하지 않고 결과에 끝까지 책임지는 주인의식이 인재 선발 기준으로 이어진다고 공식 뉴스룸에서 밝혔다. 패기는 VWBE를 실현하는 태도로 설명된다. — 출처 S-skh-parkhanul, S-skh-talent · 적용 범위: 공식 뉴스룸(임원 발언). '결과에 끝까지 책임' 검증 꼬리질문의 근거로 활용 가능.
- [REVIEW_REPORT] 후기상 SK하이닉스 면접은 Half-Day로 PT면접(팀장급, 전공/실무)과 인성면접으로 나뉘고, 인성면접이 압박형이었다는 사례·자소서 기반 질문, 'SUPEX·VWBE·패기를 자기 언어로 답하라'는 조언이 있다. — 출처 S-jp-skh-8503, S-jp-skh-8235 · 적용 범위: 후기·정리글. 임원면접 단독 후기는 부족.
- [OFFICIAL_FACT] LG 구광모 대표는 2026 신년사(2025-12 영상)에서 변곡점에서 기존 성공방식을 넘어서야 한다며 고객가치를 강조했고, LG전자 류재철 CEO는 수익 중심 성장과 속도·실행을 전략 방향으로 제시했다. — 출처 S-lg-newyear-2026, S-lge-ceo-2026 · 적용 범위: 그룹/LG전자. 세부 문구는 미확인.
- [REVIEW_REPORT] 후기·멘토 자료에 따르면 LG전자 2차 임원면접은 팀장 이상이 참여해 성장잠재력·가치관·LG에 대한 열정 등 인성 중심으로 보며, '함께 일하고 싶지 않은 사람 유형 3가지', '스스로를 10점 만점에 몇 점' 같은 질문이 보고됐다. LG Way를 직접 묻는 경우는 드물다. — 출처 S-linkareer-lg-mentor, S-jp-lge-8499, S-jasoseol-lge · 적용 범위: 개인 후기·정리글, 연도 혼재.
- [OFFICIAL_FACT] 현대자동차는 그룹 핵심가치를 바탕으로 일하는 방식 'Hyundai Way' 10가지(고객 최우선, 안전과 품질, 집요함, 도전적 실행 등)를 정립했다. — 출처 S-hmc-mainvalue · 적용 범위: 10개 항목 전체는 스니펫에서 일부만 확인.
- [OFFICIAL_FACT] 정의선 회장은 2026년을 '우려하던 위기 요인이 현실로 다가오는 해'로 규정하고 고객 관점의 체질 개선, 민첩한 의사결정, AI 내재화, 협력을 강조했으며 '문제를 숨기지 말고 빨리 수면 위로 올려 함께 해결하라'고 했다. — 출처 S-zdnet-hmg-2026, S-hmg-newyear-2026 · 적용 범위: 2026-01-05 기준. '문제 은폐 대신 공유' 메시지는 실패·위기 경험 꼬리질문 근거로 활용 가능.
- [OFFICIAL_FACT] 무뇨스 사장은 2026 신년 이메일에서 관세·규제 등 불확실성 속 2025년 매출 186조3000억원·글로벌 판매 414만 대 성과를 언급하고 현지화(인도 생산, 중국 공략)를 이어가겠다고 밝혔다. — 출처 S-hk-munoz-2026 · 적용 범위: 2026-02 보도.
- … 외 36건 (원본 JSON 참고)

### 3.3 임원·인사담당자 발언

출처 51건 · 발견 47건 (EXPERT_OPINION 24, OFFICIAL_FACT 10, RESEARCH_FINDING 9, HYPOTHESIS 4) · 질문 15건

- [EXPERT_OPINION] SK하이닉스 박한울 부사장은 직급·역할에 안주하지 않고 자기 일의 결과에 끝까지 책임지는 태도를 인재 선발 기준과 연결한다고 설명했다. — 출처 S-skhynix-parkhanul · 적용 범위: SK하이닉스 1개 임원의 공식 뉴스룸 발언(2026). 전사 공식 기준 아님.
- [EXPERT_OPINION] SK하이닉스의 한 임원은 기술 역량·스펙만으로는 부족하며 회사 문화에 녹아들어 주인의식을 갖고 끝까지 파고드는 사람이 필요하다고 보고, 이를 채용에 반영하겠다는 뜻을 밝혔다. — 출처 S-skhynix-59749 · 적용 범위: SK하이닉스 임원 1인 발언.
- [EXPERT_OPINION] 최태원 SK 회장은 2026년 5월 KBS 다큐 출연에서 AI 시대 인재로 여러 영역을 융합하는 제너럴리스트를 강조하고 '생각 근육(문제 정의)', '적응 근육(실패 후 회복·재적응)', '공감 근육', 바디 스킬을 제시했다. — 출처 S-chey-kbs-daum, S-chey-mt-0531 · 적용 범위: 총수의 일반 인재관이며 면접 평가표가 아님. 표기(4가지/3대) 불일치 존재.
- [EXPERT_OPINION] 최태원 회장은 정답을 많이 아는 사람보다 새로운 문제를 발견하고 좋은 질문을 던지는 사람이 더 중요해질 것이라고 말했다. — 출처 S-chey-mt-0701 · 적용 범위: 면접 맥락 아님. 역질문 평가 등에 간접 적용 가능(가설).
- [OFFICIAL_FACT] SK하이닉스는 2026년 6월 신입 수시채용부터 '4년제 학사 이상' 등 학력 자격 요건을 삭제한다고 밝혔고, 회사는 이를 최태원 회장의 AI 시대 인재론과 연결해 설명했다. — 출처 S-hynix-edu-newsis · 적용 범위: SK하이닉스 1개사.
- [EXPERT_OPINION] 정의선 회장은 2026년 신년 메시지에서 고객 관점이 제품에 반영됐는지 스스로 묻고, 일의 의미와 해결해야 할 진짜 문제를 다시 질문해야 한다는 취지로 말했다. — 출처 S-hmg-newyear-inews · 적용 범위: 임직원 대상 메시지. 면접 기준으로 직접 전환은 가설.
- [EXPERT_OPINION] 임원면접은 실무면접을 통과한 후보가 조직 안에서 실제로 성과를 낼 수 있는지, 리스크는 없는지 최종 확인하는 단계이며 같은 질문이라도 확인 의도가 다르다. — 출처 S-jk-16257 · 적용 범위: 취업 플랫폼 가이드. 경력·신입 혼재.
- [EXPERT_OPINION] 임원면접 답변은 경력 나열이 아니라 자신의 경험을 회사가 지금 풀어야 할 문제와 연결해야 하며, 임원면접에서는 확인의 깊이가 달라진다. 확인 포인트로 실행력·주도성·문제 해결 방식·협업 방식·조직 이해도·재현성이 제시된다. — 출처 S-jk-16257 · 적용 범위: 플랫폼 가이드(2019 추정). 확인 포인트 목록은 스니펫 요약.
- [EXPERT_OPINION] 마지막 '질문 있으세요?'는 예의가 아니라 지원자의 관심사를 확인하는 질문이며, 복지·근무시간·휴가 같은 조건 질문은 처우 협의 단계에서 하는 편이 낫다. 경력직은 임원면접 전후 레퍼런스 체크가 있을 수 있다. — 출처 S-jk-16257 · 적용 범위: 일반 가이드.
- [EXPERT_OPINION] 임원들은 '잘한 경험'보다 문제가 생겼을 때의 태도를 보며, 일이 꼬였을 때 책임을 어디서 먼저 찾는지, 설명보다 방어가 앞서는지를 살핀다. 너무 완벽한 답변, 교과서 같은 말, 조직을 평가하는 태도는 오히려 신뢰를 잃는다. — 출처 S-inthiswork-302292 · 적용 범위: 저자 미확인 칼럼. 원문 fetch 차단.
- [EXPERT_OPINION] 실무면접 통과 후 임원급이 면접관으로 들어오는 인성검증 위주 면접이 이어지며, 강점 하나를 정해 실패·성공·갈등·역경 등 반복되는 질문에 일관되게 녹여 답하는 것이 중요하다. — 출처 S-bizhankook-24927 · 적용 범위: 언론의 취업 조언 기사.
- [EXPERT_OPINION] 대기업 인사팀장 8년 경력을 밝힌 멘토는 실무면접은 통과하고 임원면접에서만 연이어 떨어지는 것은 실무진과 임원진의 평가 기준이 조금 다르기 때문으로 본다. — 출처 S-linkareer-6786836 · 적용 범위: 경력 검증 불가 멘토 답변.
- … 외 35건 (원본 JSON 참고)

### 3.4 해외 임원/리더십 면접

출처 63건 · 발견 60건 (EXPERT_OPINION 30, OFFICIAL_FACT 25, HYPOTHESIS 4, REVIEW_REPORT 1) · 질문 43건

- [OFFICIAL_FACT] Amazon의 Bar Raiser는 채용팀 외부에서 투입되는 '객관적 제3자' 면접관으로, 리더십 원칙(LP) 기준으로 후보자를 평가하고 장기 잠재력과 '기준을 높이는지'를 판단한다. — 출처 S-amz-howhires, S-amz-br-tips, S-aws-br · 적용 범위: Amazon 자사 설명. 한국 임원면접에서는 '현업과 무관한 고위 평가자' 역할 설계의 참고 모델.
- [OFFICIAL_FACT] Bar Raiser는 면접 준비 지원, LP·직무역량 관련 질문, 후보자 평가, 서면 피드백 작성을 맡으며, 면접관 의견은 Bar Raiser와 채용 매니저에게 전달되고 이들이 채용 결정을 내린다. — 출처 S-amz-howhires · 적용 범위: Amazon 공식 서술. 시뮬레이션 최종평가를 '서면 근거 피드백' 형태로 설계하는 근거.
- [OFFICIAL_FACT] Bar Raiser는 매니저·동료·기존 Bar Raiser가 추천하며 LP에 대한 집중 교육을 이수한다. Amazon은 3,600명 이상의 Bar Raiser가 있다고 밝혔다. — 출처 S-amz-howhires · 적용 범위: 자사 발표 수치, 시점 불명.
- [OFFICIAL_FACT] Amazon은 리더십 원칙을 후보자 평가의 프레임워크로 쓰며, 직무에 따라 특정 원칙 몇 개를 중점 질문한다(채용공고로 대략 추정 가능). — 출처 S-amz-howhires · 적용 범위: Amazon 한정. '회사 핵심가치 → 질문 매핑' 구조의 공식 사례.
- [OFFICIAL_FACT] Amazon 공식 팁은 STAR 구조 사용, 가능한 한 데이터 제시, 맥락 제공, LP별 1~2개 업무 일화 준비를 권한다. STAR는 외울 대본이 아니라 명확한 답변을 위한 틀이라고 설명한다. — 출처 S-amz-br-tips, S-amz-howhires · 적용 범위: Amazon 지원자 대상 공식 팁.
- [OFFICIAL_FACT] Bar Raiser는 성과 지표, 이해관계자 정렬, 의사결정 근거 같은 '구조화된 증거'를 찾는다고 한다. — 출처 S-amz-br-tips · 적용 범위: Amazon 공식 팁 글 속 Bar Raiser 개인 발언.
- [OFFICIAL_FACT] Ownership: 장기적으로 생각하고 회사 전체를 대신해 행동하며 '내 일이 아니다'라고 말하지 않는다. Have Backbone; Disagree and Commit: 사회적 응집을 위해 타협하지 않되 결정 후엔 전적으로 따른다. Customer Obsession: 고객에서 출발해 거꾸로 일한다. — 출처 S-amz-lp · 적용 범위: Amazon 원칙. 한국 기업 핵심가치(주인의식, 고객중심)와 매핑 가능하나 동일하진 않음.
- [EXPERT_OPINION] Amazon LP 개수가 자료마다 다르다: 공식 페이지 계열은 16개(2021년 'Strive to be Earth's Best Employer', 'Success and Scale Bring Broad Responsibility' 추가), Inc. 등 오래된 기사는 14개로 기술한다. 최신 공식 목록을 기준으로 해야 한다. — 출처 S-amz-lp, S-inc-amz14, S-amz-howhires · 적용 범위: 자료 시점 차이로 인한 충돌. 2021년 추가 시점은 기존 지식 기반이며 이번 검색에서 날짜 자체는 확인 못함.
- [EXPERT_OPINION] Amazon은 Bar Raiser가 묻는 질문 유형을 언론에 공유하지 않았다. 따라서 'Bar Raiser 질문'으로 유통되는 목록은 전부 3자 재구성이다. — 출처 S-fortune-amz-br · 적용 범위: 질문DB에서 Amazon 출처 질문을 OBSERVED로 표기할 때 주의.
- [REVIEW_REPORT] 준비업체·지원자 일화에 따르면 Bar Raiser는 일반 면접관(2~3개)보다 훨씬 많은 후속질문을 하며, 한 이야기당 최소 3개 이상, 어떤 지원자는 37분에 13~14개 후속질문을 받았다고 보고했다. 마지막 층위로 '무엇을 다르게 하겠는가/무엇을 배웠나'를 묻는다고 한다. — 출처 S-prep-br · 적용 범위: 상업 준비업체·개인 일화. 수치는 지표로 쓰지 말고 '한 주장에 3단 이상 파고들기' 설계 참고로만.
- [OFFICIAL_FACT] re:Work는 구조화 면접을 '모든 후보에게 일관된 질문 세트를 묻고, 답변 품질을 명확한 기준으로 평가하는 과정'으로 정의하며, 역할 관련성이 검증된 고품질 질문(브레인티저 금지)을 핵심 요소로 둔다. — 출처 S-rework-si · 적용 범위: Google 공식 가이드.
- [OFFICIAL_FACT] re:Work는 질문 작성 전에 성공에 필요한 속성을 먼저 정의하고, '직감'이나 모호한 '컬처핏' 대신 구체적 평가 영역에 집중하라고 권한다. — 출처 S-rework-si · 적용 범위: 임원면접의 '인성·조직적합' 평가도 관찰 가능한 행동 지표로 쪼개야 한다는 근거.
- … 외 48건 (원본 JSON 참고)

### 3.5 국내 면접 후기 커뮤니티

출처 93건 · 발견 26건 (REVIEW_REPORT 21, EXPERT_OPINION 4, OFFICIAL_FACT 1) · 질문 75건

- [REVIEW_REPORT] 여러 회사(삼성전자·삼성SDS·현대차·기아·KT·LG CNS·SK하이닉스)의 후기·멘토 답변이 공통으로 임원면접 질문이 자기소개서/지원서에서 출발해 꼬리질문으로 이어진다고 보고한다. — 출처 S-jp-8211, S-lk-5337876, S-lk-4238889, S-lk-3631907, S-incruit-12944, S-jss-1741, S-lk-5278187, S-comento-538204 · 적용 범위: 7개 회사, 2010~2026 후기 혼재. 개별 후기 다수가 스니펫 수준. 회사 공식 절차로 일반화 불가.
- [REVIEW_REPORT] 현대오토에버와 KT 2차(임원) 면접에서 1차 면접 답변·서류와의 일관성을 확인한다는 후기가 반복된다. 현대오토에버에서는 '1차 때 잘 답한 것과 못 답한 것을 스스로 말해보라'는 질문도 보고됐다. — 출처 S-jp-8558, S-lk-6728745, S-jp-8545 · 적용 범위: 두 회사, 잡플래닛 편집 기사 2건+링커리어 자료 1건(2026 전후). 시뮬레이터는 같은 세션 앞부분 답변과의 모순 탐지로 응용 가능.
- [REVIEW_REPORT] 삼성SDS·삼성전자·KB국민은행 후기에서 학점·어학·인턴 경력 등 약점, 또는 자소서에 수치화한 성과가 집중 검증·압박 대상이 됐다고 보고된다. — 출처 S-incruit-12542, S-comento-643050, S-lk-6027740, S-comento-306863, S-lk-4383012 · 적용 범위: 3개 회사 개별 후기, 연도 대부분 미상. 압박의 강도는 면접관 개인차가 큼(F-7 참조).
- [EXPERT_OPINION] 멘토·현직자 답변들은 압박·당황시키는 질문이 정답보다 반응·태도·회복탄력성을 보려는 의도일 수 있고, 압박을 받았다고 곧 탈락 신호는 아니라고 해석한다. 모르는 것은 인정하는 태도를 권한다. — 출처 S-lk-6799315, S-comento-570457, S-comento-643050 · 적용 범위: 익명 현직자/멘토 의견. 실제 평가표 근거 아님.
- [REVIEW_REPORT] 기아('왜 현대차가 아니라 기아'), SK하이닉스('왜 하이닉스, 왜 반도체'), 한화(방산 지원동기·'우리 회사 지원 이유'), SK C&C('다른 회사 지원 여부'), KT('KT 서비스 이용 의향'), LG CNS('오래 다니겠다는 의지') 등에서 임원 단계가 지원 의지·로열티를 경쟁사 대비로 따져 묻는다는 보고가 반복된다. — 출처 S-comento-419257, S-jss-3653, S-comento-147060, S-comento-628221, S-incruit-15225, S-jss-1741, S-jp-8556, S-lk-3631907 · 적용 범위: 6개 이상 회사. 질문 자체는 흔하지만 '경쟁사 대비'로 좁혀 묻는 패턴이 임원 단계 특징으로 보임(추정).
- [REVIEW_REPORT] 임원면접이 인성 위주라는 보고(삼성SDS '직무적인 질문은 거의 없었고', 삼성 '인성관련 질문만', 현대차 생산직 인성만)와, 임원 단계에서도 직무·기술 질문이 상당하다는 보고(현대오토에버 '기술에 대한 질문이 꽤 많았습니다', 현대차 멘토 '인성만 하시는 분이 있는데 그러다 큰일납니다', LG전자·카카오 답변)가 공존한다. — 출처 S-lk-4238889, S-incruit-19483, S-comento-629333, S-comento-458569, S-lk-5337876, S-lk-6027740, S-comento-457109 · 적용 범위: 회사·직무·면접관에 따라 달라 보임. 시뮬레이터는 인성 중심 + 직무 꼬리질문 소량 혼합이 안전(HYPOTHESIS 아님, 근거 상충 기록).
- [REVIEW_REPORT] 같은 면접 안에서도 면접관마다 태도가 크게 다르다는 보고가 있다(삼성 공정설계: 한 면접관은 웃어주고 다른 면접관은 정색·강한 압박; SK 계열: 면접관에 따라 질문 유형이 다름). 카카오뱅크는 '딱딱한 분위기', 기아는 '화기애애'로 회사 간 편차도 크다. — 출처 S-comento-456047, S-incruit-12806, S-jp-1897, S-comento-419257 · 적용 범위: 개별 후기. 시뮬레이터에서 '우호형 + 검증형' 복수 면접관 페르소나 설계 근거로 활용 가능.
- [REVIEW_REPORT] 임원면접 탈락 복기 글들은 원인을 특정하지 못하며, 답변자들은 TO(채용 인원), 운, 이직 이력, 실무-임원 평가 불일치 등을 추정한다. '면접관 반응이 좋았으니 합격'이라는 판단은 흔한 착각이라는 답변도 있다. — 출처 S-comento-538206, S-comento-629791, S-incruit-15503, S-lk-6756201, S-blind-a023z1ib · 적용 범위: 후기 기반 추정일 뿐. 시뮬레이터 최종평가에서 '합격 확률' 같은 단정적 표현을 피할 근거.
- [REVIEW_REPORT] 삼성·네이버 후기 일부는 보안서약을 이유로 구체 질문을 공개하지 않는다고 밝힌다. 공개 후기 질문 목록은 편향·불완전할 수 있다. — 출처 S-lk-3353409, S-lk-1133389 · 적용 범위: 데이터 한계 기록용.
- [REVIEW_REPORT] 롯데정보통신(임원 2:지원자 3, 공통질문), LG전자 ES사업본부(공통 후 개별), SK C&C(공통질문), 현대오토에버(5대5)에서 다대다 형식이 보고된다. — 출처 S-jss-593, S-incruit-18870, S-comento-629333, S-incruit-15225, S-incruit-19483 · 적용 범위: 4개 회사, 연도 혼재(SK C&C는 2018 전후).
- [REVIEW_REPORT] 임원 단계에서 회사 사업 방향이나 이슈에 대한 의견을 묻는 질문이 보고된다: SK 계열 석유화학 vs 신재생 투자 비중, LG전자 이미지 쇄신 방향, LG CNS 사업 영역, 기아 리콜·해외 부진 이슈, KT 직무 서비스 중 가장 중요한 것. — 출처 S-incruit-12806, S-jss-555, S-incruit-12549, S-comento-419257, S-incruit-12944 · 적용 범위: 5개 회사 개별 후기. 신입에게도 '경영자 관점' 질문이 나올 수 있다는 근거.
- [REVIEW_REPORT] SK C&C('원하지 않는 업무를 맡았을 때')와 KT('희망 직무와 다른 직무로 배치되면')에서 배치 유연성·정착 의지를 묻는 질문이 보고됐다. — 출처 S-incruit-15225, S-jp-8556 · 적용 범위: 2개 회사, SK C&C는 오래된 후기.
- … 외 14건 (원본 JSON 참고)

### 3.6 공식 원문 확인 (사용자 확인, 2026-12-16)

출처 13건 · 발견 9건 (OFFICIAL_FACT 8, ACADEMIC_FINDING 1) · 질문 0건

- [OFFICIAL_FACT] Hyundai Way는 5개 축 아래 10개 행동: 고객 최우선(최고 수준의 안전과 품질, 집요함), 도전적 실행(시도와 발전, 민첩한 실행), 소통과 협력(협업, 회복탄력성), 인재 존중(다양성 포용, 전문성), 글로벌 지향(윤리준수, 데이터 기반 사고). — 출처 S-off-hyundai-way · 적용 범위: 원문 대조 완료: 06 회복탄력성은 소통과 협력, 09·10은 글로벌 지향 아래
- [OFFICIAL_FACT] 쿠팡 리더십 원칙은 15개다(공식 페이지 명시). 이전 조사의 '전체 목록 미확인'을 해소. — 출처 S-off-coupang-lp · 적용 범위: 일부 순서는 공식 순서와 다를 수 있음
- [OFFICIAL_FACT] Amazon 리더십 원칙은 현재 16개다. 이전 조사에서 14개와 16개로 엇갈린 부분은 16개가 맞다(2021년 2개 추가). Dive Deep은 지표와 일화가 다르면 의심하고 세부까지 파고드는 태도로 설명된다. — 출처 S-off-amazon-lp · 적용 범위: 해외 기업 원칙, 꼬리 질문 설계 근거로만 사용
- [ACADEMIC_FINDING] 구조화 면접의 운영타당도는 Schmidt & Hunter(1998) .51에서 Sackett 외(2022) .42로 재추정되었고, ρ의 표준편차가 .19로 상황별 편차가 크다. 흑백 간 표준화 평균차 d=.23. — 출처 S-off-sackett-table · 적용 범위: .42는 평균이며, 개별 면접의 정확도를 보장하지 않는다
- [OFFICIAL_FACT] Google은 평가 속성(직무 지식, 문제 해결, 리더십)을 먼저 정하고, 최초 질문에 미리 설계한 꼬리 질문을 붙이며(예: 가장 중요한 목표는? 팀원 반응은? 다음에 비슷하면?), outstanding/solid/borderline/poor 4단계 루브릭으로 채점하고, 면접관 교육·보정을 따로 둔다. 리더십 기준은 직급에 따라 다르다. — 출처 S-off-rework-si-guide · 적용 범위: 4단계 예시 답변 전체는 공개 페이지에 없음
- [OFFICIAL_FACT] 평가는 답변 속 구체 사례로 기록하고 면접 직후 작성하며, '똑똑해 보인다', '좋은 학교' 같은 주관적 판단과 직무와 무관한 막연한 조직 적합성 판단을 배제한다. — 출처 S-off-rework-interviewer-training
- [OFFICIAL_FACT] OPM은 리더십 역량 28개(Leading Change, Leading People, Results Driven, Business Acumen, Building Coalitions, Fundamental) 각각에 숙련도 L1 Awareness~L5 Expert와 단계별 행동 예시를 둔다. — 출처 S-off-opm-prof-lead · 적용 범위: 미국 연방정부 모델. 한국 대기업 공식 임원 면접 기준이 아니며, 행동 수준을 판단하는 참고로만 사용
- [OFFICIAL_FACT] LG Way(비전 일등 LG, 행동방식 정도경영, 경영이념 고객을 위한 가치창조·인간존중의 경영)와 별도로 LG전자 채용 홈페이지는 인재상 4가지를 제시한다. — 출처 S-off-lg-way, S-off-lge-talent · 적용 범위: LG Way를 외웠는지 묻는 것과 그에 맞는 행동을 했는지 검증하는 것은 다른 평가
- [OFFICIAL_FACT] 삼성전자 5대 핵심가치(인재제일·최고지향·변화선도·정도경영·상생추구)와 DX부문 채용 페이지의 인재상 3가지(열정·창의혁신·인간미/도덕성)를 공식 페이지에서 확인. 이전에 '취업 플랫폼 2차 인용'으로만 있던 인재상이 공식 출처로 확인됨. — 출처 S-off-samsung-values, S-off-samsung-dx-talent, S-off-samsung-coc-2022 · 적용 범위: 행동규범의 '초일류 인자'는 문서마다 7개/8개로 다름 — 인용 시 문서명·연도 표기

## 4. 상충하는 내용 (양쪽 모두 남김)

- 창의성 면접의 존재 여부는 부문·시기별로 후기가 엇갈린다(MX: 직무+임원면접만이라는 후기, DX: 창의·직무·인성 3종이라는 후기, 2026년 3월 Q&A: 창의성 면접 없다는 의견). — 출처 S-comento-sec-creative, S-linkareer-sec-5930958
- 네이버는 2026년 전 서비스에 AI 에이전트를 전면 도입(AI 탭, 쇼핑 에이전트 등)하고 B2B 소버린 AI를 본격화하며, 내부적으로 전 직군 AI 활용으로 생산성 2배를 목표로 한다고 보도됐다. — 출처 S-newsis-naver-2026, S-sbs-naver-agent
- 2024 지디넷 기사는 '일반 직군은 WSP, 개발 직군은 WSP 없이 면접으로 컬처핏 확인'이라고 하고, 2025 기사는 '서류 합격자 대상 WSP 설문 시행'이라고만 해 개발직군 적용 여부가 상충한다. — 출처 S-zdnet-baemin-hiring, S-daum-culturefit-2025
- 임원면접은 인성·적합성 중심이라는 일반론과 달리, 현대차 등 후기에서는 면접관에 따라 임원면접에서도 직무만 묻는 경우가 보고된다. — 출처 S-comento-hmc-2nd, S-comento-exec-fail, S-bizhankook-exec
- 1차 면접관이 시간이 지나면 최종 면접관이 되며, 임원이 선호하는 '느낌'은 사람마다 달라 정해진 기준이 없다는 의견이 있다. — 출처 S-comento-566050
- 일부 출처는 임원과 실무진 기준이 다르다고 보고(S-linkareer-6786836), 다른 출처는 임원 선호에 정해진 기준이 없다고 본다(S-comento-566050). 두 관점을 모두 유지하고, 시뮬레이터는 '명시적 기준 + 면접관 성향 변수'로 설계할 것을 제안한다. — 출처 S-comento-626142, S-linkareer-6786836, S-comento-566050
- SK의 경영철학은 SKMS이며, 인재상 해설에서 VWBE(자발적·의욕적 두뇌활용), SUPEX(인간 능력으로 도달 가능한 최고 수준), 패기가 핵심 키워드로 제시된다. — 출처 S-sk-skms, S-incruit-sk
- CJ 공식 소개는 행동원칙으로 정직·열정·창의·존중을, 핵심가치로 OnlyOne·인재·상생을 제시한다. CJ는 핵심가치 적합성 검사(CFT, Culture Fit Test)를 운영한다고 밝힌다. — 출처 S-cj-intro
- 임원면접이 인성 위주라는 보고(삼성SDS '직무적인 질문은 거의 없었고', 삼성 '인성관련 질문만', 현대차 생산직 인성만)와, 임원 단계에서도 직무·기술 질문이 상당하다는 보고(현대오토에버 '기술에 대한 질문이 꽤 많았습니다', 현대차 멘토 '인성만 하시는 분이 있는데 그러다 큰일납니다', LG전자·카카오 답변)가 공존한다. — 출처 S-lk-4238889, S-incruit-19483, S-comento-629333, S-comento-458569, S-lk-5337876, S-lk-6027740, S-comento-457109
- SK하이닉스 면접 구성에 대해 '직무적합성 30분+문화적합성 30분'(2025 상반기), 'A!SK 도입 후 통합', '반나절 과제+심층 인터뷰'(2026) 등 시점별로 다른 설명이 공존한다. — 출처 S-jp-8503, S-jp-8134, S-jss-3653
- 삼성SDS 임원면접 경쟁률 추정이 '2~1.5:1'과 '10:1~20:1'로 크게 엇갈린다. 공식 수치 없음. — 출처 S-comento-314325
- 현대차·기아·LG이노텍·LG CNS 관련 답변들은 임원(2차) 면접이 직무 역량보다 조직 적합도·융화력·태도를 재확인하는 자리라고 설명한다. LG CNS 임원면접의 영어는 '간단한 수준'이라는 답변도 있다. LG 계열 인성면접 탈락 시 타 계열사 불리하다는 말은 미검증 소문이다. — 출처 S-comento-629697, S-comento-626686, S-comento-632082, S-incruit-16430, S-jp-8552
- 현대차 최종면접은 인사 차장급·부서 부장급·사업부 상무급 3인 구성인 경우가 많다는 답변과, 2022 상반기 최종에서 5분 PT 후 질의로 시작했다는 후기가 있다. — 출처 S-comento-563811, S-lk-3130102
- 포스코DX·CJ올리브네트웍스·중견 보안 SW(안랩·이글루·케이사인·지란지교)는 임원면접 실제 질문 후기를 확보하지 못했다. 포스코 지원자 스스로 '정보가 많지 않아'라고 적었고, 보안 SW 쪽은 기술면접 후기나 유료 예상질문 목록뿐이다. 블라인드 질문글은 댓글을 볼 수 없었다. 공기업 전산직 꼬리질문 깊이는 답변 간 상충한다. — 출처 S-comento-567871, S-comento-639351, S-lk-6431817, S-reportworld-ahnlab, S-comento-189964, S-jss-jiran, S-velog-naver2021, S-blind-kia, S-blind-coupang2, S-blind-skax, S-jp-8488, S-jp-8490, S-lk-4068971, S-incruit-12587, 
- Amazon 리더십 원칙은 현재 16개다. 이전 조사에서 14개와 16개로 엇갈린 부분은 16개가 맞다(2021년 2개 추가). Dive Deep은 지표와 일화가 다르면 의심하고 세부까지 파고드는 태도로 설명된다. — 출처 S-off-amazon-lp

영상끼리, 또는 영상과 다른 자료 사이에서 엇갈리는 내용 (시뮬레이터는 어느 한쪽으로 단정하지 않는다):

- **임원면접에서 직무 역량을 묻는가**: 신입에게는 '무엇을 할 수 있느냐'를 묻지 않는다(기아 채용 채널) · 세부 기술 답변은 필요 없다 (YT-ah8hlVN7wyw@01:12, YT-UyNqtomOIyk@02:37) ↔ 면접관에 따라 임원면접에서도 직무를 묻는다는 후기와 영상 (S-comento-hmc-2nd, S-bizhankook-exec)
- **긴장·말이 길어지는 것**: 긴장하거나 말이 길어지는 것은 크게 문제 삼지 않는다 (YT-ah8hlVN7wyw@06:25, YT-ah8hlVN7wyw@09:18) ↔ 장황한 답은 보고 습관이 나쁘다는 신호, 30초 안에 핵심을 전달해야 한다 (YT-2_9U66aHwOY@05:49, YT-DObDCV09L9Q@04:30)
- **약점·실수를 말할지**: 질병·실수·약점은 굳이 꺼내지 말라 (YT-DObDCV09L9Q@04:09) ↔ 개인사 질문에는 솔직하게 답하라, 실패 경험 질문은 실제로 나온다 (YT-PG3vRKM6h0A@04:36)
- **경험보다 태도인가**: 경험보다 태도를 본다 (YT-PG3vRKM6h0A@00:44, YT-UyNqtomOIyk@03:00) ↔ 본인 역할·행동·결과로 증명해야 한다 (YT-DObDCV09L9Q@02:15, YT-2_9U66aHwOY@03:31)
- **회사 수치를 정확히 알아야 하는가**: 매출 같은 작은 사실 오류는 넘어간다(회사명 오기는 안 됨) (YT-ah8hlVN7wyw@08:02) ↔ 회사 수치를 묻는 질문이 후기에 있다

## 5. 사이트별 조사 기록

| 사이트 | 주제 | 검색어 | 찾음 | 얻은 내용 | 원문 접근 | 제한 | 대체 출처 | 추가 조사 필요 |
|---|---|---|---|---|---|---|---|---|
| samsungcareers.com | 삼성 인재상·채용 | WebFetch 직접 시도 | 0 | 0 | False | session network blocked (ENOTFOUND) | 잡플래닛 news-8211 인재상 인용 | True |
| news.samsung.com / semiconductor.samsung.com | 삼성전자 2026 신년사, 핵심가치 | 삼성전자 2026 신년사 전영현 노태문, 삼성 인재상 핵심가치 … | 4 | 2 | False | WebFetch blocked | 뉴시스, 비즈워치 보도 | False |
| news.skhynix.co.kr | 신년사, VWBE·패기·주인의식 | SK하이닉스 인재상 SKMS VWBE 패기 2026 신년사 곽노정, SK 인재상 패기 SUPEX … | 6 | 3 | False |  | futurechosun 신년사 보도 | False |
| lg.co.kr / lg.com / lge.co.kr | LG 신년사, LG전자 경영방향 | LG전자 인재상 LG Way 정도경영 2026 신년사 류재철 | 8 | 2 | False |  | CEO스코어데일리 | True |
| hyundai.com / hyundaimotorgroup.com | Hyundai Way, 2026 신년회 | 현대자동차 인재상 핵심가치 …, Hyundai Way 10가지 …, 현대자동차 2026 신년사 정의선 무뇨스 | 6 | 3 | False |  | zdnet, 한국경제 | True |
| navercorp.com | 네이버 2026 AI 에이전트 전략 | 네이버 인재상 채용 … 최수연 … | 5 | 0 | False |  | 뉴시스, SBS Biz | True |
| kakaocorp.com | 2026 신년 메시지, 신입 크루 메시지, 신입 공채, 신충헌 | 카카오 인재상 신뢰 충돌 몰입 …, 카카오 신입 공채 2025 전형 …, 카카오 일하는 방식 핵심가치 … | 8 | 4 | False |  | 문화일보 | False |
| coupang.jobs | LP, Bar Raiser, Interview tips | 쿠팡 Leadership Principles … Bar Raiser 후기, Coupang leadership principles …, 쿠팡 리더십 원칙 15가지 정리 … | 7 | 4 | False |  | 잡코리아 기업분석(LP 목록) | True |
| toss.im | 코어밸류, 컬처 에반젤리스트, 사업 이슈 | 토스 비바리퍼블리카 컬처핏 면접 후기 core value 채용, 토스 코어밸류 8가지 … | 12 | 3 | False |  | 잡코리아 분석, 원티드 콘텐츠 | True |
| cjnews.cj.net | CJ 인재상, 2026 신년사 | CJ올리브네트웍스 인재상 …, CJ그룹 2026 신년사 … | 8 | 2 | False |  | 한국경제 | True |
| samsungsds.com | CES 2026 AX | 삼성SDS 2026 신년사 이준희 AI 풀스택 인재상 면접 후기 | 1 | 1 | False |  | 디지털데일리 | True |
| ksign.com | 케이사인 인재상·채용 | 케이사인 KSign 회사 소개 …, 케이사인 채용공고 사람인 잡코리아 … | 0 | 0 | False | 검색 결과에 노출되지 않음 | 인크루트 기업정보, 보안뉴스, 뉴스와이어 | True |
| jobplanet.co.kr | 삼성·SK하이닉스·LG전자·KT 면접 정리, 배민 문화, CJ | 삼성전자 임원면접 후기 …, SK하이닉스 임원면접 후기 …, LG전자 임원면접 후기 …, KT 신입 채용 … 임원면접 후기, 케이사인 면접 후기 잡플래닛 … | 12 | 8 | False | 콘텐츠 기사는 공개, 회사별 면접후기 목록 상세는 로그인 필요할 수 있음(시도 안 함) |  | True |
| community.linkareer.com | 삼성·LG·현대·LG CNS·SDS 후기/멘토 답변 | (위 회사별 후기 질의들) | 30 | 5 | False |  |  | True |
| comento.kr | 삼성 창의성면접, 현대차 2차, 카카오 2차, LG CNS 임원면접, 임원면접 탈락 이유 | (회사별 후기 질의), 임원면접 탈락 이유 인사담당자 … | 10 | 5 | False |  |  | False |
| people.incruit.com / incruit.com | KT·LG CNS·SDS 후기, 케이사인 기업정보 | (회사별 후기 질의), 케이사인 … | 15 | 5 | False |  |  | True |
| jobkorea.co.kr | 토스·쿠팡 기업분석, SK하이닉스 기업심층분석 | 토스 … 컬처핏, 쿠팡 리더십 원칙 15가지 … | 6 | 2 | False | 기업리뷰/면접후기 상세는 로그인 가능성(시도 안 함) |  | True |
| jasoseol.com | LG전자·LG CNS 후기 | LG전자 임원면접 후기 …, LG CNS 신입 면접 후기 … | 5 | 1 | False | 일부 요약은 로그인 후 전체 확인; LG CNS 글은 'AI 페르소나 작성'으로 표시돼 미채택 |  | True |
| teamblind.com | 토스 컬처 인터뷰, 쿠팡 2차 면접 | 토스 … 컬처핏 면접 후기, 쿠팡 … Bar Raiser 후기 | 6 | 1 | False | login for full posts/comments |  | True |
| catch.co.kr | 케이사인 공고 | 케이사인 채용공고 … | 8 | 0 | False |  |  | True |
| saramin.co.kr | 케이사인 면접후기 | 케이사인 면접 후기 잡플래닛 사람인 임원면접 | 1 | 0 | False | 회사별 후기 미노출 |  | True |
| velog.io | 네이버 2021 합격 후기 | 네이버 개발자 신입 면접 후기 … | 2 | 1 | False |  |  | True |
| cse.snu.ac.kr | 네이버페이·카카오 공채 공고 전재 | 네이버 신입 개발자 채용 전형 … | 4 | 1 | False |  |  | False |
| zdnet.co.kr | 현대차 신년사, 배민 채용·우아콘, LG CNS 실적 | (여러 질의) | 5 | 4 | False |  |  | False |
| newsis.com / news.tf.co.kr / hankyung.com / khan.co.kr / ddaily.co.kr / dealsite.co.kr / inthenews.co.kr / theguru.co.kr / boannews.com / newswire.co.kr / munhwa.com / ceoscoredaily.com | CEO 메시지·사업 이슈 보도 | (회사별 신년사·이슈 질의) | 40 | 16 | False |  |  | False |
| dt.co.kr / bizwatch.co.kr / segye.com / bizhankook.com / inthiswork.com | 면접 탈락 요인 설문, 임원면접 vs 실무면접 | 인사담당자 설문 면접 탈락 이유 1위 …, 대기업 인사 임원 인터뷰 임원면접 … | 20 | 5 | False |  |  | True |
| web.archive.org |  |  | 0 | 0 | False | 시도 안 함 — WebFetch가 두 호스트에서 ENOTFOUND로 실패해 세션 지침에 따라 추가 fetch 중단 |  | False |
| news.skhynix.co.kr | SK하이닉스 임원 인재관 | SK하이닉스 뉴스룸 인재상 임원 인터뷰 | 14 | 3 | False | WebFetch 미시도(정책상 스니펫만) |  | True |
| v.daum.net / mt.co.kr / fnnews.com (최태원 보도) | SK 총수 인재관 | 최태원 회장 인재상 발언, 최태원 4가지 근육 | 25 | 3 | False |  | heraldk.com, insight.co.kr | False |
| jobkorea.co.kr | 임원면접 가이드, 인사담당자 설문 | 잡코리아 임원면접 평가 포인트, 인사담당자 설문 최종면접 탈락 | 8 | 4 | False | WebFetch 미시도 |  | True |
| inthiswork.com | 임원면접 칼럼, 리크루터 관점 탈락 사유 | 임원 면접관 평가 기준, 임원면접 탈락 이유 | 8 | 2 | False | WebFetch 호스트 차단 | 검색 스니펫 | True |
| comento.kr | 임원면접 Q&A | 임원면접 합격 요소, 임원면접 탈락 | 8 | 2 | False | 일부 답변 로그인 필요 여부 미확인 |  | True |
| community.linkareer.com | 멘토 Q&A, 인재상 정리 | 임원면접 탈락 이유, KT 인재상 | 12 | 2 | False | 일부 게시판 로그인 가능성 |  | True |
| cio.com (CIO Korea) | 임원 채용 면접 | 임원 면접 인사 담당 임원 | 8 | 3 | False |  |  | False |
| bizhankook.com | 임원면접 인성검증 | 임원 면접관 합격자 공통점 | 2 | 1 | False |  |  | False |
| newstomato.com | 사람인 설문 보도 | 부정적 질문 탈락 80.2%, 압박질문 유형 | 3 | 2 | False |  |  | False |
| fnnews.com / kyeonggi.com / segye.com / magazine.hankyung.com | 취업포털 설문 보도 | 인재상 부합 58.2%, 면접 실수 설문, 책임감 48.1% | 10 | 5 | False |  |  | False |
| maily.so / brunch.co.kr | 면접 코칭 칼럼 | CEO 면접 보는 것 | 5 | 2 | False |  | brunch.co.kr/@elfpenguin/2271 | False |
| samsungcareers.com | 삼성 인재상 | 삼성 인재상 핵심가치 공식 | 0 | 0 | False | WebFetch 호스트 차단; 검색 결과에도 미노출 | semiconductor.samsung.com 행동규범, news.samsung.com | True |
| semiconductor.samsung.com / news.samsung.com | 삼성 핵심가치, 면접 현장 기사 | 삼성 핵심가치 인재제일, 삼성전자 뉴스룸 면접관 | 18 | 3 | False |  |  | False |
| eng.sk.com / people.incruit.com | SK SKMS 인재상 | SK그룹 인재상 SKMS | 16 | 2 | False |  |  | True |
| lg.co.kr / globalcareers.lge.com | LG Way | LG 인재상 LG Way | 18 | 2 | False |  |  | True |
| talent.hyundai.com / hyundaimotorgroup.com / inews24.com | 현대차 인재상, 정의선 발언 | 현대자동차 인재상, 정의선 인재 발언 | 24 | 2 | False | 인재상 원문 미노출 |  | True |
| lotte.co.kr | 롯데 핵심가치 | 롯데 인재상 핵심가치 | 9 | 1 | False |  |  | True |
| newsroom.posco.com | 포스코 인재상 | 포스코그룹 인재상 | 9 | 1 | False |  |  | False |
| cj.net / cjnews.cj.net | CJ 가치체계 | CJ 인재상 정직 열정 창의 | 16 | 1 | False |  |  | False |
| hanwhawm.com / hanwhasystems.com / newspim.com | 한화 핵심가치 | 한화 핵심가치 도전 헌신 정도 | 10 | 2 | False |  |  | True |
| recruit.kt.com | KT 인재상 | KT 인재상 KT Way | 0 | 0 | False | 공식 페이지 검색 미노출 | community.linkareer.com | True |
| recruit.navercorp.com / kakaocorp.com | 네이버·카카오 인재상 | 네이버 채용 인재상, 카카오 인재상 | 9 | 2 | False | 공식 인재상 원문 미노출 | news.bizwatch.co.kr | True |
| jp.indeed.com | CEO 면접(해외) | CEO가 말하는 면접에서 보는 것 | 2 | 1 | False |  |  | False |
| hankyung.com | 채용 컨설턴트 인터뷰 | CEO 채용 기준 인터뷰 | 2 | 1 | False |  |  | False |
| amazon.jobs | Amazon LP | Amazon leadership principles list ..., WebFetch leadership-principles | 3 | 1 | False | WebFetch blocked (ENOTFOUND) | aboutamazon.com 스니펫 | True |
| aboutamazon.com / aws.amazon.com | Bar Raiser, LP, 면접 팁 | Amazon Bar Raiser interview role leadership principles, aboutamazon bar raiser tips STAR provide data | 20 | 5 | False | WebFetch 불가 환경 — 스니펫만 |  | True |
| rework.withgoogle.com | Google 구조화 면접, 루브릭 | re:Work structured interviewing guide rubric, rework structured interviewing behavioral hypothetical follow-up | 6 | 2 | False | WebFetch blocked (ENOTFOUND) | thinkwithgoogle.com, Scribd 사본(미열람) | True |
| opm.gov (+cedar.opm.gov) | 구조화 면접, 척도, 프로브, 리더십 숙련수준 | OPM structured interview behaviorally anchored rating scale, OPM probes What was your role, OPM proficiency levels leadership | 15 | 5 | False | WebFetch blocked (ENOTFOUND) | webarchive.library.unt.edu 사본(미시도), doi.gov 역량모델 | True |
| gov.uk / assets.publishing.service.gov.uk / copfs.gov.uk | Success Profiles 척도·패널 채점 | UK civil service success profiles behaviours scoring 1-7, civil service 7 Outstanding 4 Acceptable | 15 | 4 | False | WebFetch 불가 환경 — 스니펫만 | gov.scot candidate guide | True |
| 대학 HR (caltech, purdue, uky, rit, sc.edu, umass, k-state) | 프로브, 평정척도 | Caltech behavioral interview guide probing, BARS interview leadership university HR | 18 | 7 | False | WebFetch 불가 환경 — 스니펫만 |  | True |
| spencerstuart.com | 임원 평가 프레임 | Spencer Stuart how to assess executive leaders, Spencer Stuart interviewing for CEO, five essential qualities | 18 | 5 | False | WebFetch 불가 환경 — 스니펫만, 일부 본문 미노출 | aesc.org 요약, fortune.com | True |
| egonzehnder.com | 잠재력 모델 | Egon Zehnder potential model curiosity insight engagement determination | 14 | 1 | False | WebFetch 불가 환경 — 스니펫만 |  | False |
| kornferry.com / store.kornferry.com | KF4D, Interview Architect | Korn Ferry Four Dimensions, Korn Ferry Interview Architect probing | 18 | 2 | False | Interview Architect는 유료 | rc-hr.com/Scribd 비공식 사본(미사용) | True |
| russellreynolds.com / insurancejournal.com / fortune.com | Leadership Span, 임원 면접 신호 | Russell Reynolds leadership span assessment, Stamoulis superlatives, Fortune silent mistakes CEO race | 30 | 4 | False | WebFetch 불가 환경 — 스니펫만 | Allmind 2차 요약, ACM careers 재게재 | True |
| heidrick.com | 민첩성 평가 | Heidrick & Struggles executive assessment learning agility | 19 | 1 | False | WebFetch 불가 환경 — 스니펫만 |  | False |
| mckinsey.com | 이사회 CEO 후보 질문 | McKinsey board interview guide for prospective CEOs | 18 | 1 | False | 본문 질문 목록 미노출 |  | True |
| shrm.org | C-suite 선호 질문, 갈등 해결 질문 | SHRM favorite job interview questions C-suite | 17 | 2 | False | 일부 회원 전용 가능, 스니펫만 |  | True |
| topgrading.com / wikipedia / lever / workable / manatal / recruitee / notion / goodreads / docs.google.com | Topgrading 연대기 면접, TORC | Topgrading chronological threat of reference check TORC, topgrading.com truth motivator, Who A Method push pull, Topgrading low points boss rating | 50 | 8 | False | WebFetch 불가 환경 — 스니펫만, 원서 미열람 | 독자노트·벤더 요약 | True |
| teamblind.com | Topgrading 경험담 | Topgrading interview threat of reference check | 2 | 1 | False | 앱/로그인 벽 가능 |  | False |
| glassdoor.* | 임원 윤리 질문 보고 | executive interview questions ethical dilemma | 3 | 1 | False | login wall 가능 |  | True |
| 준비업체(designgurus, tryexponent, yardstick, prachub, rocketblocks, techprep, interviewing.io, dev.to, medium) | we vs I, 지표 검증 프로브, Bar Raiser 후속질문 | behavioral interview probe we vs I ownership, interview follow-up verify metrics baseline, Amazon Bar Raiser dive deep follow-up | 50 | 7 | False | WebFetch 불가 환경 — 스니펫만 |  | False |
| askamanager.org / warwick.ac.uk / exec.com / indeed / workable | 실패·윤리·이직 질문 의도, 반사실 질문 | executive interview questions intent failure ethical dilemma, counterfactual probe interview | 35 | 5 | False | WebFetch 불가 환경 — 스니펫만 |  | True |
| community.linkareer.com / linkareer.com | 삼성·SDS·하이닉스·현대·기아·네이버·토스·은행 임원/최종면접 후기, 멘토 Q&A | 삼성전자 임원면접 후기 질문, 삼성SDS 임원면접 후기 합격, SK하이닉스 최종면접 후기 질문, 현대자동차 2차 임원면접 후기 질문, 네이버 최종면접 컬처핏 면접 후기 질문, 기아 임원면접 질문 후기 blind | 45 | 20 | False | WebFetch DNS 차단(세션 네트워크). 스니펫만 | 검색엔진 스니펫, 동일 주제 코멘토/인크루트 글 | True |
| www.jobplanet.co.kr | 삼성·하이닉스·LG전자·현대오토에버·KT·기아·SKT·카카오뱅크 면접 정리 기사 | 삼성전자 임원면접 후기 질문, KT 임원면접 후기 질문 신입, 현대오토에버 2차면접 임원 질문 후기 일관성 탈락 | 18 | 11 | False | WebFetch DNS 차단; 프리미엄 후기는 로그인 | 검색 스니펫 | True |
| comento.kr | 임원면접 Q&A(삼성·하이닉스·LG·현대·기아·한화·카카오·KB·공기업·이글루) | 삼성 임원면접 탈락 이유 면탈 복기, LG CNS 임원면접 후기 질문, 공기업 최종면접 임원면접 후기 질문 전산직 | 55 | 24 | False | WebFetch 미시도(동일 차단 추정), 스니펫만 |  | True |
| people.incruit.com | SDS·SK C&C·LG CNS·현대오토에버·롯데정보통신·한화시스템·KT·LG이노텍 면접후기 | SK C&C 임원면접 후기, 한화시스템 임원면접 후기 질문, 롯데정보통신 임원면접 후기 | 40 | 12 | False | 스니펫만; 여러 글이 묶여 요약되어 URL 귀속 불확실 |  | True |
| jasoseol.com | 합격후기 블로그(하이닉스·LG전자·LG CNS·SK C&C·롯데·KT·포스코), 기업 후기 페이지 | SK C&C 임원면접 후기, 롯데정보통신 임원면접 후기, 지란지교 면접 후기 대표 면접 | 15 | 6 | False | 기업 후기 페이지는 로그인(더미 텍스트 노출) | 자소설닷컴 블로그 글 스니펫 | True |
| www.teamblind.com | 삼성·기아·카카오뱅크·쿠팡·SK AX 임원면접 질문글 | teamblind 삼성 임원면접 질문, 기아 임원면접 질문 후기 blind, 카카오 2차 면접 임원 컬처핏 후기 질문 | 8 | 3 | False | 댓글은 로그인 필요; 도입부만 |  | True |
| m.jobkorea.co.kr | LG전자·LG디스플레이·현대차 합격후기 | LG전자 임원면접 후기 | 7 | 2 | False | 스니펫만 |  | True |
| m.catch.co.kr / www.catch.co.kr | SK C&C·SKT·이글루 면접후기 | SK C&C 임원면접 후기, 케이사인 면접 후기 | 3 | 0 | False | 스니펫에 내용 없음/후기 미등록 |  | True |
| www.reportworld.co.kr / www.happycampus.com / kmong.com | 유료 면접 자료(안랩·SKT·LG CNS·포스코DX) | 안랩 임원면접 후기 질문, SK텔레콤 최종면접 임원 후기 질문 | 12 | 0 | False | paywall; 실제 후기 아님 → 미채택 |  | False |
| v.daum.net | SKT 1박2일 합숙 면접 기사, 토스·당근 컬처핏 기사 | SK텔레콤 심층면접 후기 질문 1박2일 합숙 인성, 토스 컬처핏 면접 후기 질문 | 2 | 2 | False |  |  | False |
| magazine.hankyung.com | 달라진 삼성 채용(SDS 인사 임원 강연) | 삼성SDS 임원면접 질문 tistory | 1 | 1 | False |  |  | False |
| www.coupang.jobs | Bar Raiser, Interview tips, Leadership Principles | 쿠팡 면접 후기 Leadership Principles 질문 bar raiser 한국 | 5 | 2 | False |  |  | True |
| prepfully.com | Coupang TPM 가이드 | 쿠팡 면접 후기 Leadership Principles 질문 bar raiser 한국 | 2 | 1 | False |  |  | False |
| velog.io | 네이버 2021 신입 합격 후기 | 네이버 신입 개발자 최종면접 임원 인성 질문 후기 tistory velog | 1 | 0 | False | 제목만 노출 |  | True |
| www.glassdoor.com | KT 인터뷰 리뷰 | KT 임원면접 후기 질문 신입 | 3 | 0 | False | 로그인 벽 추정, 내용 미노출 |  | True |
| toss.im / prachub.com / inthiswork.com | 토스 채용 FAQ, 컬처핏 준비 가이드(비후기) | 토스 컬처핏 면접 후기 질문 | 4 | 0 | False |  |  | True |
| news.sktelecom.com / cjnews.cj.net / news.samsung.com | 공식 뉴스룸(채용 소개) | SK텔레콤 심층면접 후기 질문 1박2일 합숙 인성, CJ올리브네트웍스 최종면접 임원 후기 | 7 | 0 | False | 스니펫에 면접 질문 정보 없음 |  | True |
| zdnet.co.kr / m.saramin.co.kr / brunch.co.kr / goodinfo.leedolife.com / www.inflearn.com / www.wanted.co.kr | 주변 자료(회사 소개, 일반 블로그) | 이글루코퍼레이션 OR 이글루시큐리티 최종면접 후기, 케이사인 면접 후기, 쿠팡 면접 후기 ... | 7 | 0 | False |  |  | False |
| web.archive.org |  |  | 0 | 0 | False | 미시도: WebFetch 자체가 두 도메인에서 DNS 차단되어 추가 호스트 시도 중단(도구 지시) |  | True |
| hyundai.com | Hyundai Way | 공식 페이지 직접 열람(사용자) | 예 | 5개 축·10개 행동 | 예 (사용자 확인) | 없음 |  | 축-행동 묶음 원문 대조 |
| coupang.jobs | 리더십 원칙 | 공식 페이지 직접 열람(사용자) | 예 | 15개 원칙 | 부분 (13번 이후 순서 불확실) | 원문 대조 시 Cloudflare 확인 화면 — 우회하지 않음 |  | 공식 순서 |
| amazon.jobs | Leadership Principles | 공식 페이지 직접 열람(사용자) | 예 | 16개 원칙, Dive Deep 설명 | 예 (사용자 확인) | 원문 대조 시 atoz.amazon 으로 이동, 네트워크 정책상 열지 못함 |  |  |
| annualreviews.org | Sackett 외 2022 타당도 | 비교표 직접 열람(사용자) | 예 | .51/.42/SD .19/d .23 | 표만 | 원문 대조 시 Cloudflare 확인 화면 — 우회하지 않음 | 2차 요약(비구조화 .38→.19) | 원 논문 Table 3 문장 |
| opm.gov | 구조화 면접, 리더십 숙련도 | 공식 페이지·PDF 직접 열람(사용자) | 예 | 정의, 28개 역량, L1~L5, Accountability·Decisiveness 단계별 예시 | 예 (사용자 확인) | 없음 |  | 다른 역량의 단계별 예시 전문 |
| rework.withgoogle.com | 구조화 면접 가이드, 면접관 교육 | 새 주소로 직접 열람(사용자) | 예 (이전 주소 404) | 4요소, 평가 속성 3개, 꼬리 질문 예시, 4단계 루브릭, 면접관 교육 원칙 | 예 (사용자 확인) | 없음 |  | 샘플 루브릭 문서의 단계별 예시 답변 |
| lge.co.kr / LG 공식 | LG Way, LG전자 인재상 | 공식 페이지 직접 열람(사용자) | 예 | LG Way 구조, 인재상 4개 | 예 (사용자 확인) | 없음 |  | 정확한 URL 기록 |
| samsung.com / 삼성전자 DX 채용 | 핵심가치, 인재상, 행동규범 | 공식 페이지 직접 열람(사용자) | 예 | 핵심가치 5개 정의, 인재상 3개, 초일류 인자 | 예 (사용자 확인) | samsungcareers.com은 여전히 열리지 않음 | DX부문 채용 페이지 | DS부문 인재상 표현 차이 |
| jobplanet.co.kr | 면접 후기 | 메인 화면(사용자) | 메인만 | 임원면접 자료로 쓸 내용 없음 | 아니오 | 후기 목록은 로그인 영역 — 열지 않음 | 공개 스니펫(이전 조사) | 동의 기반 사용자 제보 |
| teamblind.com | 임원면접 질문글 | 메인 피드(사용자) | 아니오 | 없음 | 아니오 | 로그인 |  |  |
| catch.co.kr | 면접 후기 | 접속(사용자) | 아니오 | 없음 | 아니오 | 접속 오류 |  | 재시도 |

## 6. 열지 못한 자료

- WebFetch 전체(resolve.cambridge.org, apps.it.purdue.edu, arxiv.org) — blocked: 세션 네트워크 허용 목록 밖 호스트(getaddrinfo ENOTFOUND). 모든 자료를 검색 스니펫 수준으로만 기록함
- Sackett et al. 2022 원문 Table 3 (전체 타당도 수치·SD) — paywall(APA) + 오픈 PDF 호스트 차단
- Campion et al. 1997 15개 구조 요소 전체 목록 — paywall(ProQuest/Wiley); 스니펫에 목록 없음
- Levashina et al. 2014 명제·평정척도·probing 절의 상세 수치 — 오픈 PDF 호스트 차단
- Kristof-Brown 2005 P-O 적합 효과크기, Arthur 2006 준거별 수치 — 원문 미열람(스니펫 잘림)
- BARS(행동기준평정척도)가 면접 평가자간 일치도에 미치는 효과를 직접 검증한 메타분석 수치 — not found(검색 스니펫에서 확인 못함)
- RISS/DBpia 임원면접 특화 국내 논문 — not found(공개 스니펫 수준에서 임원면접 특화 실증 연구 미발견)
- WebFetch 전반(samsungcareers.com, news.samsung.com 시도) — blocked — 세션 네트워크에서 호스트 미허용(ENOTFOUND). 이후 모든 자료는 검색 스니펫으로만 확인
- 잡플래닛·캐치·잡코리아·사람인 회사별 면접후기 원문 목록 — 원문 미열람(fetch 차단) + 상세 후기는 로그인 필요한 경우가 많음. 로그인 시도 안 함
- 블라인드 게시글 전문 — login (일부 스니펫만 노출)
- 자소설닷컴 LG CNS 상세 요약 — login — 검색 요약에 '로그인 후 전체 확인 가능'으로 표시
- 케이사인 면접 후기·인재상 — not found — 공개 검색 결과에 없음
- 쿠팡 LP 전체 목록, 토스 8개 코어밸류 전체 목록, 현대 Hyundai Way 10개 전체 — 공식 페이지 존재하나 fetch 차단으로 스니펫 일부만 확인
- samsungcareers.com (삼성 인재상 페이지) — blocked: WebFetch 호스트 미허용(ENOTFOUND, 세션 네트워크 정책)
- inthiswork.com 원문(302292, 319956 등) — blocked: WebFetch 호스트 미허용
- WebFetch 전반 — blocked: 두 번 시도 모두 네트워크 정책으로 실패, 이후 스니펫만 사용
- 추가 WebSearch(압박·돌발 질문 사례, 언론 임원 인터뷰, 네이버·카카오 공식 인재상) — 세션 공유 검색 한도(200회) 소진
- 대한상의 100대 기업 인재상 보고서 PDF, law.go.kr 평가표 — not fetched: WebFetch 차단
- amazon.jobs Leadership Principles 페이지(WebFetch) — blocked — 세션 네트워크 허용 도메인 밖(ENOTFOUND). 검색 스니펫으로 대체
- rework.withgoogle.com 구조화 면접 가이드·샘플 루브릭(WebFetch) — blocked — ENOTFOUND. 스니펫·3자 사본 요약으로 대체
- opm.gov Structured Interviews 가이드·리더십 숙련수준 PDF(WebFetch) — blocked — ENOTFOUND. 스니펫으로 대체; 역량별 앵커 본문 미확보
- Korn Ferry Interview Architect 프로브 문구 — paywall — 유료 상품. 비공식 사본(rc-hr.com, Scribd)은 사용하지 않음
- Spencer Stuart '15 Questions That Gauge Leadership Ability'(Inc.)·'Five Essential Qualities' 본문 — not found in snippets — WebFetch 차단 환경, 본문 미확인
- McKinsey 'A board interview guide for prospective CEOs' 질문 목록 전문 — blocked(WebFetch 불가) — 일부 스니펫만
- Glassdoor·Blind 후기 전문 — login wall 가능 + WebFetch 불가 — 스니펫만
- 추가 검색(BCG 2026 'What boards expect of top executive candidates', Amazon LP별 예시질문, '5년 후' 질문 의도) — 세션 WebSearch 예산 소진 — 미수행
- web.archive.org — 미시도(WebFetch 자체가 차단 환경)
- community.linkareer.com 본문(WebFetch) — blocked: 세션 네트워크 DNS 차단(getaddrinfo ENOTFOUND)
- www.jobplanet.co.kr 본문(WebFetch) — blocked: 세션 네트워크 DNS 차단
- 기타 모든 후기 사이트 본문 — blocked: WebFetch 불가로 시도 중단(동일 원인). 스니펫만 사용
- 팀블라인드 댓글 — login (검색 결과에도 질문글 도입부만 노출)
- 자소설닷컴 기업 합격후기 페이지(지란지교·삼성SDS 등) — login (스니펫에 더미/샘플 텍스트만 노출)
- 잡플래닛 프리미엄 면접후기(현대오토에버 premium_reviews 등) — login/paywall
- 리포트월드·해피캠퍼스 유료 면접 자료 — paywall (실제 후기 여부도 불명, 미사용)
- 케이사인·지란지교·안랩·이글루 임원면접 후기 — not found (검색 결과 없음)
- 추가 검색(카카오·쿠팡·토스·은행·CJ·포스코 심화) — 공유 WebSearch 예산(200회) 소진으로 중단
- re:Work 샘플 루브릭 문서의 단계별 예시 답변 — 공개 가이드 페이지에 실려 있지 않음
- 잡플래닛 후기 목록, 블라인드 질문글·댓글 — 로그인 영역 — 열지 않음
- samsungcareers.com 인재상 원문 — 여전히 열리지 않음 (DX부문 채용 페이지로 대체)

## 7. 추가 조사 필요 / 제안

- 네트워크 허용 목록에 arxiv.org, apps.it.purdue.edu, cambridge.org, accesson.kr를 추가하면 오픈액세스 원문(Levashina 2014, Sackett 2023 focal, LLM-judge 논문, KSIOP 논문)을 FULL_TEXT로 재확인 가능.
- BARS가 면접 신뢰도·타당도에 주는 효과: Levashina 2014의 rating scale 절과 Taylor & Small(2002) 원문을 기관 구독으로 확인 필요.
- 자체 검증 데이터셋: 임원면접 모의 답변 100~200개에 대해 HR 전문가 2~3인이 앵커 기준으로 채점 → AI 채점과의 일치도(ICC/QWK)와 반복 채점 분산 측정.
- 후속질문의 효과(과장 감소 vs 증가)는 연구 근거가 상반·희소하므로 앱 내 A/B 테스트(후속질문 유무, 사전 안내 유무)로 확인 권장.
- 한국 기업 임원면접 평가요소 실증연구는 KCI에서 '임원면접', '최종면접', '인성면접 타당도' 키워드로 기관 접근을 통해 추가 탐색 필요.
- 세션 네트워크에 공식 채용/뉴스룸 도메인(samsungcareers.com, news.samsung.com, coupang.jobs, toss.im, kakaocorp.com, hyundai.com, ksign.com 등)을 허용하면 FULL_TEXT로 인재상·핵심가치 원문 확보 가능
- 쿠팡 LP 전체, 토스 코어밸류 8개, Hyundai Way 10개, LG Way 원문은 공식 페이지에서 직접 수집 필요(현재 목록을 지어내지 않음)
- 케이사인 등 중견 보안기업은 공개 정보가 거의 없음 — 회사 채용 공고(ksign.com), DART 사업보고서(사업 개요·리스크), 보안 전문지 인터뷰로 보완
- 실제 임원면접 질문은 합격자 대상 설문/사용자 제출(동의 기반) 데이터로 수집하는 것이 합법적이고 신뢰도 높음
- CJ올리브네트웍스·LG CNS·삼성SDS의 회사 고유 인재상과 2026 CEO 신년사 원문 확인 필요
- 삼성전자 부문별(DS/DX/MX) 면접 구성은 후기가 상충 — 최신 채용 공고 기준 확인 필요
- 언론의 실명 임원 인터뷰(인사담당 임원의 최종면접 기준)는 이번 검색에서 직접 확보하지 못함: 검색 한도 회복 후 '인사총괄 부사장 채용 인터뷰', '면접위원 임원 인터뷰' 등 매체명 결합 검색 필요.
- samsungcareers.com, recruit.kt.com, recruit.navercorp.com, careers.kakao.com, careers.lg.com, talent.hyundai.com 인재상 원문: 세션 네트워크 허용 후 WebFetch로 FULL_TEXT 확보 권장.
- 압박·돌발 질문 실제 사례(OBSERVED)는 회사별 후기 수집 에이전트 결과와 병합 필요.
- 대한상의 100대 기업 인재상 보고서 PDF 원문 확인(연도별 키워드 순위).
- 기업 채용 유튜브(삼성 '삼성커리어스', SK 'SK Careers' 등) 영상 설명란의 임원 발언은 video 에이전트 결과와 교차 확인.
- OPM 'Proficiency Levels for Leadership Competencies' PDF 원문(Accountability, Decisiveness, Integrity/Honesty 등 L1~L5 예시)을 네트워크 허용 후 FULL_TEXT로 확보하면 리더십 앵커를 공식 문구로 채울 수 있음.
- re:Work 샘플 루브릭(원본 Google Doc)을 허용 도메인에서 직접 열람해 outstanding/solid/borderline/poor 서술 확인 필요.
- UK Success Profiles 등급별 Behaviour 서술(gov.uk PDF)과 COPFS 7점 척도 중간 라벨(2,3,5,6) 확인 필요.
- Amazon 16개 LP 전문과 2021년 추가 원칙 설명을 공식 페이지에서 FULL_TEXT로 확보.
- 반사실 기여(counterfactual) 프로브에 대한 권위 있는 HR 가이드가 없음 — 학술 에이전트 결과(구조화 면접 프로빙 연구)와 교차 필요.
- BCG(2026) 'What boards expect of top executive candidates', Spencer Stuart 'Five Essential Qualities' 본문 — 검색 예산 회복 후 재시도.
- '장기 근속/5년 후' 질문 의도에 대한 공식·권위 출처 미확보 — 국내 기업 자료와 결합 필요.
- WebFetch 차단으로 모든 후기가 SEARCH_SNIPPET이며 URL 귀속이 추정인 항목이 많음 → linkareer.com, jobplanet.co.kr, comento.kr, people.incruit.com 허용 후 원문 대조 필요.
- 카카오·네이버·쿠팡·토스의 신입 개발자 최종(컬처핏/임원) 실제 질문 후기 부족 → velog/tistory 개인 회고글 추가 검색(예산 회복 후).
- 포스코DX·CJ올리브네트웍스·롯데이노베이트 최근(2024~2026) 임원면접 후기 부족 → '롯데이노베이트 임원면접', 'CJ 최종면접 후기' 등 신사명·그룹명으로 재검색.
- 중견 SI/보안 SW(케이사인·이글루·안랩·지란지교) 임원/대표 면접 후기 사실상 없음 → 잡플래닛/캐치 면접후기 탭(공개분), 원티드 인터뷰 콘텐츠, 회사 공식 블로그 채용 인터뷰로 보완.
- 은행 IT 임원면접은 국민·우리 일부만 확보, 신한·하나·IBK 디지털 직무 미확보.
- 공기업은 한전KDN 외 기관별(코레일·한국전력·LH 전산직) 최종면접 후기 미확보.
- 자체 수집: 앱 사용자 대상 '실제 받은 임원면접 질문' 동의 기반 제보 폼을 두면 보안서약·로그인 제약 없이 최신 데이터 확보 가능.
- 한국 대기업 임원 면접 실제 사례(기업별 최종 면접 질문, 합격·불합격 사례)는 여전히 부족 — 동의 기반 사용자 제보가 가장 확실한 경로
- 임원급 평가와 실무급 평가의 차이(경영 관점, 조직 관점, 장기 기여)를 직접 다룬 국내 자료 추가 필요
- 성과 과장·기여도 부풀리기를 찾아내는 질문 전략: 현재 VERIFY_METRIC·VERIFY_OWNERSHIP·CHECK_CONSISTENCY 규칙과 Amazon Dive Deep 설명으로 설계했으나, 실제 효과는 사용 데이터로 확인 필요
