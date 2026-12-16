# 질문 시드 JSON 형식

파일 하나 = 카테고리 하나: `backend/src/main/resources/seed/questions/<category>.json`
최상위는 배열이다.

```json
[
  {
    "code": "JAVA-001",
    "category": "JAVA",
    "topic": "JVM 메모리 구조",
    "difficulty": 1,
    "interviewerQuestion": "자바 프로그램이 실행되면 JVM이 메모리를 몇 가지 영역으로 나눠서 쓰는데요, 어떤 영역들이 있고 각각 무엇을 저장하는지 설명해 주시겠어요?",
    "choices": [
      { "text": "Heap에는 객체, Stack에는 메서드 호출 프레임과 지역변수, Method Area에는 클래스 메타데이터가 저장된다", "correct": true },
      { "text": "...", "correct": false },
      { "text": "...", "correct": false },
      { "text": "...", "correct": false }
    ],
    "choiceExplanation": "정답이 왜 정답이고 오답은 어디가 틀렸는지 2~4문장",
    "modelAnswer": "면접장에서 입으로 말하듯 쓴 모범 답변 3~6문장. 결론 → 근거 → 실무 예시 순서.",
    "keywordGroups": [["heap", "힙"], ["stack", "스택"], ["method area", "메서드 영역", "메타스페이스", "metaspace"]],
    "followUps": ["그럼 StackOverflowError와 OutOfMemoryError는 각각 어느 영역에서 왜 나나요?", "GC는 어느 영역을 대상으로 하나요?"],
    "source": "자주 나오는 질문 (원투코딩·개발자 장고 자바 편 등)"
  }
]
```

규칙
- `code`: `<CATEGORY>-<3자리 번호>`, 파일 안에서 유일.
- `category`: JAVA, SPRING, JPA, DATABASE, NETWORK, OS, DATA_STRUCTURE, DESIGN_PATTERN, WEB, HTML_CSS, JAVASCRIPT, TYPESCRIPT, REACT, SECURITY, INFRA, EXPERIENCE, AI_USAGE, PROJECT 중 하나.
- `difficulty`: 1(기본) · 2(1~3년차 필수) · 3(심화/꼬리질문 수준).
- `importance`: 면접 출제 빈도. 3 단골 · 2 자주 · 1 가끔. 모의 면접에서 4:2:1 가중치로 뽑힌다.
- `importanceBasis`: 중요도의 근거. `PUBLIC_SOURCES`(공개 질문 모음 등장 횟수) · `AI_ESTIMATE`(자료 부족으로 AI 추정). 자세한 기준은 [importance.md](importance.md).
- `frequencySources`: 이 질문이 실린 공개 기술면접 질문 모음 GitHub 저장소(`owner/repo`) 목록.
- `interviewerQuestion`: 면접관이 면접자에게 말하듯 존댓말 구어체. "~에 대해 설명해 주시겠어요?", "~해 보신 적 있으세요? 있다면…" 등. 질문만 던지는 문제집 말투 금지.
- `choices`: 정확히 4개, `correct: true`는 정확히 1개. 오답은 실제로 헷갈리는 흔한 오해로 만든다. 정답 위치는 서버가 섞으므로 신경 쓰지 않아도 된다.
- `keywordGroups`: 좋은 주관식 답변이라면 반드시 들어가야 할 개념 3~6개. 한 그룹 안은 같은 뜻의 표기(한글/영문/약어)로, 소문자로 쓴다. 부분 문자열로 비교하므로 너무 짧은 표기(예: "io")는 피한다.
- `followUps`: 실제 면접처럼 이어지는 꼬리질문 2~3개.
- JSON 문자열 안의 큰따옴표는 이스케이프. 파일은 `python3 -m json.tool`로 검증되어야 한다.
