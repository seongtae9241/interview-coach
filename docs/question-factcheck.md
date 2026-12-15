# 질문 은행 사실 검증 기록 (2026-12)

832문항 전체를 분야별로 나눠 점검했다. 기준: 질문이 모호하지 않은지, 정답 선택지만 옳고 오답은 분명히 틀린지, 해설·모범답안·꼬리질문의 사실(버전·기본값·수치·법령)이 맞는지, 정답이 가장 긴 선택지라서 길이로 찍히지 않는지, 키워드 채점 단어가 모범답안에 들어 있는지.

결과: 정답이 유일하게 가장 긴 문항 비율 66% → 15%, 모범답안에 없는 키워드 그룹 49문항 → 0문항. 아래는 분야별 수정 기록이다(파일 끝의 "확인 결과 문제없음"은 검증했지만 맞아서 그대로 둔 주장).

## ai_usage.json 사실 검증 로그 (43문항)
- AI_USAGE-042: "2026년 1월 시행된 AI 기본법" → 정식 법명(인공지능 발전과 신뢰 기반 조성 등에 관한 기본법), 시행일 2026-01-22, 채용 관련 판단·평가가 고영향 AI 영역에 포함된다는 내용으로 구체화. 해설과 출처에도 반영 (근거: 법률 국문본 [시행 2026. 1. 22.], 뉴시스 2026-01-21 보도)
- AI_USAGE-041: "MCP는 Anthropic이 공개한 프로토콜" → "Anthropic이 처음 공개한 뒤 여러 회사가 함께 쓰는 개방형 프로토콜"로 수정. 현재 상황에 맞춰 단일 회사 소유처럼 읽히지 않게 함
- AI_USAGE-023: 해설의 "2026년 면접은 …로 옮겨 가고 있다"(시점을 단정한 주장) → "최근 면접은"으로 완화
- 확인 결과 맞아서 유지: Spring Security 6에서 WebSecurityConfigurerAdapter 제거(005), EventSource는 GET만 지원(014), 출력 토큰 단가가 보통 입력보다 비쌈(015), 요청 수와 토큰 수를 함께 보는 속도 한도(031). 특정 모델 버전이나 컨텍스트 크기를 단정하는 문장은 없음(001은 도구 이름만 언급하고, 선택지는 "가장 성능 좋은 AI"처럼 일반화함)
- 선택지 길이 편향 수정: 23문항 (AI_USAGE-001~023). 정답이 유일하게 가장 긴 문항 53% → 13%
- 키워드 보정: 0문항

## data_structure.json 변경 로그 (48문항 검토)

## 사실 정정
- DATA_STRUCTURE-005: 트리화 조건이 "노드 8개 이상"으로 모호했고, 리스트 복귀는 "노드가 6개 이하로 줄면"이라고 무조건적으로 서술됨 → 정답·해설·모범답안 수정: "노드가 8개 이상인 버킷에 추가될 때(=8개를 넘을 때) + 용량 64 이상이면 트리화, 64 미만이면 리사이즈. UNTREEIFY_THRESHOLD(6)는 리사이즈로 버킷이 나뉠 때 적용되며, 삭제 시에는 트리가 충분히 작아지면 리스트로 복귀" (근거: OpenJDK HashMap 소스. putVal의 binCount >= TREEIFY_THRESHOLD-1, split()의 lc <= UNTREEIFY_THRESHOLD, removeTreeNode의 구조 검사)
- DATA_STRUCTURE-009: 정답에 힙 조건이 "부모가 자식보다 항상 작거나(최소 힙) 큰"으로 되어 있었고, 최대 힙에 맞지 않는 "최솟값 확인 O(1)" 표현이 있었음 → "작거나 같은/크거나 같은", "루트 확인 O(1)"로 수정 (힙 정의)
- DATA_STRUCTURE-033: 정답의 완전 이진 트리 정의가 "마지막 레벨만 왼쪽부터 채운다"로 불완전했음 → "마지막 레벨 외엔 꽉 차 있고 마지막 레벨은 왼쪽부터 채운다"로 수정 (표준 정의)
- DATA_STRUCTURE-034: 정답에서 레벨 순회를 "큐로 깊이순 방문"이라고 해 DFS(깊이 우선)로 오해될 수 있었음 → "큐로 얕은 레벨부터 차례로 방문"으로 수정
- DATA_STRUCTURE-043: 모범답안의 "리눅스 CFS 스케줄러도 레드-블랙 트리"는 2026년 기준으로 낡은 내용(커널 6.6에서 기본 스케줄러가 EEVDF로 바뀜) → "리눅스 커널 스케줄러(CFS, 커널 6.6부터는 EEVDF)의 실행 큐도 레드-블랙 트리"로 수정 (EEVDF도 rbtree 기반의 증강 트리 사용)

## 그 밖의 편집 (개수만 기록)
- 길이 편향 수정: 22문항 (001-006, 010-017, 019, 021, 024, 033, 034 등). 오답을 같은 길이의 구체적이지만 틀린 메커니즘으로 바꾸고, 정답은 줄였음. 정답이 유일하게 가장 긴 문항 58% → 22%
- 키워드 누락 수정: 2문항 (018: modelAnswer에 "시간복잡도 O(n×m)→O(n+m)" 추가 / 022: "캐시 적중률·캐시 미스" 추가)
- 검토 결과 문제가 없었던 항목: ArrayList 1.5배 증가, HashMap 0.75 로드 팩터와 64/8/6 상수, 정렬 안정성(퀵·힙 불안정, 병합·TimSort 안정, 기본형은 Dual-Pivot Quicksort), 다익스트라 O(E log V), 유니온 파인드 α(n), 스킵 리스트 평균 O(log N)/최악 O(N), Redis listpack, IdentityHashMap 선형 탐사, consistent hashing 3/4 이동

## database.json 사실 검증 로그 (57문항 전수 확인)

- DATABASE-009: EXP "InnoDB와 PostgreSQL은 … 비용이 작은 쪽을 희생 트랜잭션으로" → InnoDB는 즉시 감지해 보통 변경 행 수가 적은 작은 트랜잭션을 롤백, PostgreSQL은 deadlock_timeout(기본 1초) 뒤 검사해 관련 트랜잭션 중 하나를 중단 (MySQL 매뉴얼 Deadlock Detection, PostgreSQL deadlock_timeout)
- DATABASE-008: EXP "일반 SELECT는 X 락이 있어도 대기하지 않음" → 기본 격리 수준 기준, InnoDB SERIALIZABLE(일반 SELECT를 잠금 읽기로 바꿈)은 예외라고 명시
- DATABASE-013: EXP의 EXPLAIN ANALYZE 설명 보강 → 실제로 실행되므로 PostgreSQL에서 UPDATE/DELETE에 쓰면 데이터가 바뀜(트랜잭션 안에서 롤백 필요)
- DATABASE-014: MA "auto increment는 8바이트 정도" → "INT나 BIGINT라 4~8바이트"
- DATABASE-040: EXP "Hash Join은 등가 조건에서만 쓸 수 있고" / MA "범위 조건에는 못 씁니다" → 이점은 등가 조인에서 나오며 MySQL 8.0.20부터 BNL을 없애고 비등가 조인에도 해시 조인을 씀. MA에 "8.0.18부터 지원, 8.0.20부터 BNL 대체, Sort Merge Join은 안 씀" 추가 (MySQL 8.0 매뉴얼 Hash Join Optimization, 8.0.20 릴리스 노트)
- DATABASE-049: EXP "(email, deleted_at) 복합 유니크는 활성 행 중복을 막지 못한다" → 기본 동작 기준이며 PostgreSQL 15+의 NULLS NOT DISTINCT는 예외라고 명시 (오답 "DB 종류와 상관없이 완벽하게"는 여전히 틀림)
- 확인 결과 문제없음 (지정된 의심 항목 포함): MySQL 해시 조인 8.0.18 도입(DATABASE-040); InnoDB는 외래키 컬럼에 인덱스가 없으면 자동 생성, PostgreSQL은 참조하는 쪽에 자동 생성 안 함(DATABASE-057); InnoDB 기본 REPEATABLE READ·PostgreSQL 기본 READ COMMITTED, RR 일관된 읽기는 첫 읽기 시점 스냅샷, 갭 락/넥스트 키 락은 잠금 읽기·UPDATE·DELETE에서만 걸리고 일반 SELECT는 MVCC(DATABASE-007/030/044); PostgreSQL MVCC는 힙에 이전 튜플을 남기고 VACUUM으로 정리, WAL은 redo 성격(DATABASE-007/025/031); HikariCP 기본 maximumPoolSize 10·connectionTimeout 30초; Redis 6 I/O 스레드(명령 실행은 단일 스레드); InnoDB 5.5부터 기본 엔진; MongoDB 16MB 문서 크기 제한; TRUNCATE 암묵적 커밋(MySQL/Oracle) 대 PostgreSQL 롤백 가능

선택지 길이 편향만 손본 문항: 37개(DATABASE-001~037). 키워드만 손본 문항: 12개(DATABASE-003/004/008/009/013/022/023/026/033/035/036/037 — modelAnswer에 키워드 문구 추가, DATABASE-009는 키워드 '짧게'도 추가).
길이 편향: 64%(37/57) → 14%(8/57).

## design_pattern.json 변경 로그 (46문항 검토)

## 사실 정정
- DESIGN_PATTERN-012: 오답 보기에 "@Transactional은 public 메서드에서만 동작"이라는 전제가 들어 있었는데, Spring Framework 6.0부터는 클래스 기반(CGLIB) 프록시에서 protected·package-private 메서드도 지원하므로 낡은 내용임 → 해당 전제를 빼고 "내부 호출된 메서드를 JVM이 private으로 취급한다"는, 명백히 틀린 메커니즘으로 바꿈 (근거: Spring Framework 6.0 레퍼런스의 @Transactional 메서드 가시성 설명)
- DESIGN_PATTERN-040: 정답이 "한 트랜잭션엔 한 애그리거트만 수정한다"고 단정했음. 이는 권장 지침이고 모범답안도 예외를 인정함 → "원칙적으로 한 트랜잭션에선 한 애그리거트만 수정한다"로 완화 (근거: Vernon, Effective Aggregate Design)

## 그 밖의 편집 (개수만 기록)
- 길이 편향 수정: 21문항 (001-007, 009, 010, 012, 014, 015, 019, 021, 022, 024-026, 028, 029 등). 정답이 유일하게 가장 긴 문항 65% → 21%
- 키워드 누락: 없었음
- 검토 결과 문제가 없었던 항목: SOLID 정의, GoF 분류, 스프링 이벤트 기본 동기 실행, 템플릿-콜백(JdbcTemplate), HandlerAdapter, 프록시 내부 호출 문제, CQRS/Saga/DDD 설명, 테스트 더블 정의

## experience.json 사실 검증 로그

## 사실(법률) 수정
- EXPERIENCE-069: choiceExplanation "지시자에게 책임이 있다고 해서 수행한 사람의 책임이 사라지지 않는다"(단정) → "동의받은 목적 밖 이용·제공은 개인정보 보호법 위반 소지가 크고, 실제로 처리한 사람의 책임이 당연히 사라지는 것도 아니다"로 완화 (개인정보 보호법 제18조 목적 외 이용·제공 제한)
- EXPERIENCE-069: modelAnswer 대안 "가명 처리한 통계 데이터"(가명정보를 동의 없이 마케팅 분석에 쓸 수 있다는 식으로 읽힐 수 있음; 가명정보는 제28조의2의 통계작성·과학적 연구·공익적 기록보존 목적과 안전조치 요건이 붙음) → "개인을 식별할 수 없는 집계 통계처럼 법과 사내 규정이 허용하는 형태의 데이터"로 바꿈. 확인 창구도 "보안 담당자" → "개인정보 보호책임자나 법무"로 바꿈 (제31조 개인정보 보호책임자)

그 밖의 기술 관련 주장(CORS 와일드카드와 credentials 동시 사용 불가, Vite VITE_ 변수의 번들 포함, STOMP는 WebSocket 위 서브프로토콜, SSE 단방향, Flyway 체크섬, Render 무료 플랜 슬립/휘발성 디스크)은 정확하다고 확인해 그대로 두었다.

## 길이 편향/키워드만 고친 항목
- 길이 편향: 001–058 중 58문항에서 오답 선택지를 다시 썼다(구체적이지만 틀린 근거를 붙임). 정답 선택지 가운데 약 45개는 의미를 유지한 채 줄였다. 정답이 유일하게 가장 긴 비율 75% → 9% (정답이 유일하게 가장 짧은 비율 9%)
- 키워드: 5문항(025, 030, 032, 033, 036). 그룹에 맞는 용어가 들어가도록 modelAnswer에 짧은 구절을 추가함

## html_css.json 사실 검증 로그 (25문항)
- HTML_CSS-005: 형제 간 마진 겹침을 "BFC(flow-root)·부모 padding으로 피할 수 있다"고 함 → BFC/padding은 부모-자식 겹침만 막고 같은 BFC 안 형제 겹침은 못 막음. 정답·해설·모범답안을 "부모를 flex/grid로 + gap", 부모-자식 겹침은 flow-root/padding으로 구분해 수정 (CSS2.1 8.3.1 collapsing margins)
- HTML_CSS-009: 정답 "flex와 align-items: center"만으로는 가로 정렬이 안 됨 → "justify-content·align-items: center"로 수정, 해설 보강
- HTML_CSS-011: 정답 "em은 부모 폰트" → "font-size에선 부모, 그 외 속성에선 자기 요소 폰트 크기"로 정밀화. %도 "속성마다 기준이 다름(width·padding=포함 블록 너비, font-size=부모 폰트)"으로 해설·모범답안 수정 (CSS Values 4)
- HTML_CSS-010: 캐스케이드 설명에 @layer(캐스케이드 레이어가 명시도보다 먼저 비교됨) 보강
- HTML_CSS-003: inline의 width/height 무시는 비대체 요소 한정(img 등 대체 요소 예외) 명시
- HTML_CSS-018: "WCAG 기준 4.5:1" → "WCAG AA 일반 텍스트 4.5:1"로 정밀화
- 길이 편향 전용 수정(선택지 길이 조정): 13문항. 정답 최장 비율 48% → 0%
- 키워드 수정: 0문항 (기존 누락 없음)

## infra.json 사실 검증 로그 (55문항 전수 확인)

## 사실 정정
- INFRA-006: modelAnswer "Render는 유료 인스턴스에서만 무중단 배포" → "Render는 헬스체크 통과 후 트래픽 전환 방식의 무중단 배포를 하며, 영구 디스크를 붙인 서비스는 예외" (Render Docs Deploys/Disks: 디스크가 있으면 zero-downtime 비활성화. '유료 전용'은 공식 근거 없어 삭제)
- INFRA-027: modelAnswer server.shutdown=graceful에 "Spring Boot 3.4부터는 기본값" 추가 (Spring Boot 3.4 릴리스 노트)
- INFRA-028: choiceExplanation "그룹 내 병렬성 상한=파티션 수"를 "일반 컨슈머 그룹 기준"으로 한정하고 Kafka 4.x share group은 별도 모델이라고 명시 (KIP-932)
- INFRA-032: modelAnswer GETDEL에 "(Redis 6.2 이상)" 추가 (Redis 공식 문서: GETDEL은 6.2.0부터 지원)
- INFRA-036: modelAnswer "0분 59초 100번 + 1분 0초 100번 → 2초 사이 200번" → "1초 남짓 사이 200번" (산술 오류)
- INFRA-052: "latest는 마지막으로 푸시된 이미지에 붙는 관례 태그" → "태그를 지정하지 않으면 붙는 기본 태그이고, 마지막으로 latest로 푸시된 이미지를 가리킬 뿐" (Docker: 다른 태그로 푸시하면 latest가 자동으로 옮겨지지 않음) — 해설도 같은 취지로 수정
- INFRA-020: 정답 선택지 "RabbitMQ는 소비되면 지워지는 큐" → "RabbitMQ 기본 큐는…" (RabbitMQ Streams(3.9+)는 메시지를 보존하므로 한정)

## 검증 결과 문제없음 (변경 없음)
- INFRA-031: 62^7 = 3,521,614,606,208 ≈ 3.52조 → "7자리면 3조 개가 넘는 조합" 맞음
- INFRA-032: GETDEL은 Redis 6.2+ 맞음 (위에서 버전 명시만 추가)
- INFRA-051: Lambda 최대 실행 시간 15분(900초) 맞음
- INFRA-027: probe 의미(readiness 실패=엔드포인트 제외, liveness 실패=kubelet 재시작, startup probe, SIGTERM→terminationGracePeriodSeconds 후 SIGKILL) 맞음
- INFRA-010: Render 무료 웹 서비스 15분 무요청 시 스핀다운 맞음
- INFRA-046: 99.9% SLO의 30일 에러 버짓 ≈ 43분 맞음
- 이 파일에는 ALB idle timeout, Nginx proxy_read_timeout, Redis AOF appendfsync 관련 주장이 없음

## 길이 편향·키워드만 수정한 문항
- 길이 편향: 24문항(INFRA-001~024) 선택지 재작성 — 정답이 유일하게 가장 긴 비율 67% → 23%
- 키워드 누락: 6문항 수정(INFRA-010, 011, 021, 022는 modelAnswer에 용어 추가 / INFRA-023, 030은 keywordGroups 동의어 추가)
- 해설 문장을 다듬은 문항: INFRA-002, 017 (바뀐 오답 내용에 맞춤)

## java.json fact-check log (55 items)
- JAVA-001: The answer said static variables live in Method Area/Metaspace → it now says static values (and String Pool) are on the Heap, in the Class object, in HotSpot JDK 8+; Method Area holds class metadata and the runtime constant pool (HotSpot implementation)
- JAVA-002 / JAVA-047: "G1 is the default since Java 9" → "default on server-class machines" (JEP 248 ergonomics)
- JAVA-008: treeify condition was "8 nodes or more" → now "more than TREEIFY_THRESHOLD (8) and table capacity >= 64; below 64 it resizes instead"; the resize trigger is now stated as size > capacity × load factor (HashMap source)
- JAVA-012: "volatile guarantees only visibility" → now "visibility and limits on reordering" (JMM happens-before)
- JAVA-018: "if serialVersionUID is missing, the compiler computes it" → "the serialization runtime computes it from the class structure" (Serializable javadoc)
- JAVA-021: "JIT code is never saved to a file" → "it is kept in the in-memory code cache and does not change .class files" (softened because of AOT caches in recent JDKs)
- JAVA-026: "println holds a synchronized block" → "PrintStream's lock (synchronized historically, an internal lock object in newer JDKs)"
- JAVA-027: "var arrived in Java 11" → "var arrived in 10 (JEP 286)"; also, switch expressions, text blocks and record were not "made final in 17" → now final in 14/15/16, sealed in 17
- JAVA-035: "the common ForkJoinPool has about as many threads as CPU cores" → "one fewer than the number of cores" (ForkJoinPool.commonPool parallelism)
- JAVA-037: explanation now adds that ReentrantLock was the recommended alternative because synchronized pinned virtual threads in Java 21, and that JEP 491 in Java 24 mostly fixes this (verified)
- JAVA-047: "generational ZGC became the default in a later version" → "added in 21 (JEP 439), default in 23 (JEP 474), non-generational mode removed in 24 (JEP 490)" (openjdk.org JEPs; URLs added to source)
- JAVA-049: "catching Exception means you also catch Error" → "catching Throwable catches Error; catching Exception too broadly is a separate anti-pattern"
- JAVA-014: virtual thread pinning claim (JEP 491, JDK 24) checked → correct, kept
- No compressed-OOPs / 32GB claims in this file
- Length bias: correct choice uniquely longest 37/55 (67%) → 11/55 (20%); choices rewritten in JAVA-001~037 (distractors made more specific; some correct answers tightened), explanations adjusted to match
- Keywords: JAVA-007 and JAVA-022 had keyword groups missing from modelAnswer → modelAnswer text added ("타입 안정성", "성능")

## javascript.json 사실 검증 로그 (49문항)
- JAVASCRIPT-023: "WeakMap 키는 반드시 객체" → ES2023부터 등록되지 않은 심볼도 키 가능하다고 해설·모범답안 수정 (ES2023 Symbols as WeakMap keys)
- JAVASCRIPT-027: 해설 "숫자 enum은 임의 숫자 대입 허용" → TS 5.0부터 범위 밖 숫자 리터럴은 에러, number 타입 값은 여전히 대입 가능으로 정밀화. 오답도 이 기준에 맞춰 명확히 틀린 문장으로 교체. 모범답안에 Node 타입 제거 실행/TS 5.8 erasableSyntaxOnly에서 enum 불가 추가
- JAVASCRIPT-033: "Vite는 의존성을 esbuild로 사전 번들링" → Vite 7까지 esbuild/Rollup, Vite 8(2026-03)부터 Rolldown으로 수정 (https://vite.dev/blog/announcing-vite8)
- JAVASCRIPT-038: setTimeout 콜백에서 던진 에러도 "Uncaught (in promise)"로 뭉뚱그림 → Promise reject는 (in promise), 콜백 throw는 일반 Uncaught로 구분
- JAVASCRIPT-039: "Ignition이 바이트코드로 바꾼다" → 바이트코드 생성 후 Ignition이 실행, Sparkplug·Maglev 중간 계층 언급 추가
- JAVASCRIPT-005: 이벤트 루프 순서(콜스택 비면 마이크로태스크 전부 → 태스크 하나) 검증, 정확함. 정답 문구 간결화만
- 길이 편향 전용 수정: 30문항(001~030). 정답 최장 비율 61% → 8%
- 키워드 수정: 4문항 (003 '호출되는 방식' 동의어 추가, 005 모범답안에 '싱글 스레드', 007 '느슨한/엄격 동등 비교', 017 '가비지 컬렉션(GC)'), 006 키워드가 'allsettled' 부분일치로만 맞던 것을 'rejected'로 실제 매칭

## jpa.json fact-check log (40 items)
- JPA-038: "@Where deprecated in Hibernate 6.3 (replaced by @SQLRestriction), @SoftDelete added in 6.4" checked → correct, kept. Official javadoc confirms the @SQLRestriction "since 6.3" part (URL added to source). The 6.4 version for @SoftDelete comes only from a secondary source; the official javadoc confirms the annotation exists but shows no version
- JPA-013: "AUTO mode always flushes before JPQL" → nuance added: Hibernate flushes only when the query touches tables with pending changes (query spaces)
- JPA-023: one distractor depended on Lombok not supporting private access → the explanation now says @NoArgsConstructor does support access = PRIVATE, and protected is chosen to follow the JPA spec
- JPA-035: "the full-column UPDATE statement is built at application startup" → softened to "a fixed statement is built in advance and reused" (timing differs across Hibernate versions)
- JPA-012 / JPA-019 / JPA-029: explanations completed to match the new distractors (getReference is the one that skips the DB query; JOIN FETCH is INNER by default; LAZY can be declared on @OneToOne)
- JPA-008: modelAnswer now says the lazy field holds a proxy (it used to be missing from the answer)
- Length bias: correct choice uniquely longest 32/40 (80%) → 8/40 (20%); choices rewritten in JPA-001~032
- Keywords: JPA-001, 008, 018, 021, 026 had keyword groups missing from modelAnswer → modelAnswer text added (동일성, 프록시, API 스펙, 생산성·유지보수, 컴파일 시점)

## network.json 사실 검증 로그 (43문항 확인)

- NETWORK-006: QUIC/HTTP/3 설명이 "TLS 1.3 내장으로 왕복 감소"로만 모호 → 새 연결 1-RTT, 재연결 0-RTT 가능(0-RTT는 재전송 공격 위험, 멱등 요청 한정), HPACK/QPACK 구분 명시 (RFC 9000/9001/9114)
- NETWORK-007: "TLS 1.3은 (EC)DHE 키 교환만 사용해 전방 비밀성 보장" → 정적 RSA 키 전송 제거, (EC)DHE 기반으로 전방 비밀성 기본 확보(세션 재개 PSK 단독 모드는 예외), 전체 핸드셰이크 TLS 1.2의 2-RTT → 1.3의 1-RTT 추가 (RFC 8446)
- NETWORK-020: 모범답안 "슬로 스타트는 ACK마다 두 배씩 증가" → ACK마다 cwnd가 늘어 RTT마다 약 두 배; 해설에 AIMD는 Reno 기준이며 리눅스 기본은 CUBIC 명시 (RFC 5681)
- NETWORK-003 / NETWORK-025: TIME_WAIT 지속 시간 미기재 → RFC상 2MSL, 리눅스는 60초 고정(TCP_TIMEWAIT_LEN) 명시
- NETWORK-013: "WebSocket은 HTTP/1.1 Upgrade로 시작" 단정 → 보통 HTTP/1.1 Upgrade, HTTP/2·3에서는 Extended CONNECT (RFC 8441/9220)
- NETWORK-002: 해설의 "DNS는 UDP 53" → TC 플래그/영역 전송 시 TCP 53 단서 추가
- NETWORK-011: preflight 조건 예시(JSON Content-Type, Authorization, PUT/DELETE)를 정답 보기에서 해설로 이동(정확성 유지)
- 검증 결과 문제 없음 확인: DNS 512바이트/EDNS0, DHCP 67/68, 사설 대역, AWS 서브넷 예약 주소, 중복 ACK 3회 빠른 재전송, SYN 쿠키 ISN+1, HTTP 상태 코드(401/403/406/413/415), Content-Type 기반 preflight

길이 편향/키워드 전용 수정: 29문항(NETWORK-001~029) 선택지 재작성(정답 축약·오답 구체화), 키워드 누락 4문항(001, 002, 010, 024) 모범답안 보강.
길이 편향: 83% (36/43) → 16% (7/43)

## os.json 사실 검증 로그 (50문항 확인)

- OS-008: "리눅스는 CFS처럼 공정성을 고려한 스케줄러를 써 왔다" → CFS는 2.6.23부터 기본이었고 6.6 커널부터 EEVDF로 교체되었음을 모범답안·해설에 명시 (https://docs.kernel.org/scheduler/sched-eevdf.html)
- OS-003: "프로세스 전환 시 TLB를 반드시 비워야 함" → TLB 플러시 또는 PCID/ASID 태그로 구분(태그 지원 시 플러시 불필요)으로 정정
- OS-002: "프로세스 전환은 TLB 플러시 수반" → TLB 무효화·캐시 효율 저하, PCID/ASID 지원 시 일부 완화로 완화
- OS-029: "TLS를 쓰면 sendfile 경로를 쓸 수 없다"(일반화) → Kafka 브로커에서 TLS를 켜면 JVM 암호화 때문에 제로 카피 불가로 범위 한정 (kTLS를 쓰는 서버는 예외라서)
- OS-046: "Redis AOF는 everysec이 기본" → AOF는 기본 비활성이며, AOF를 켰을 때 appendfsync 기본값이 everysec
- OS-024: 모범답안에 Spring Boot 3.4부터 graceful shutdown이 기본값임을 반영(해설과 일치)
- 검증 결과 문제 없음 확인: 톰캣 기본 max 200/min-spare 10, K8s 유예 30초·137=128+9, JEP 491(JDK 24) 피닝 해소, spring.threads.virtual.enabled(Boot 3.2+), Compressed OOPs ~32GB, x86-64 4(5)단계 페이지 테이블, InnoDB 커밋마다 redo flush 기본, Java NIO Selector=epoll(리눅스)

길이 편향/키워드 전용 수정: 30문항(OS-001~030) 선택지 재작성, 키워드 누락 1문항(OS-011) 모범답안 보강.
길이 편향: 60% (30/50) → 0% (0/50)

## project.json 사실 검증 로그 (47문항 전수 확인)

## 사실 정정
- PROJECT-017: 오답 "@Async는 호출마다 새 스레드를 만들어 준다"는 일부 설정에서는 실제로 맞는 말이라 오답으로 쓸 수 없었음. Boot 없는 순수 Spring의 SimpleAsyncTaskExecutor나 Boot에서 가상 스레드를 켠 경우가 그렇다. → 오답을 명확히 틀린 "@Async 메서드는 호출 스레드에서 그대로 실행된다"로 교체. 해설은 "Boot 기본 실행기 큐는 사실상 무제한이라 작업을 거절하지 않는다"로 고침 (Spring Boot task execution 문서: 기본 ThreadPoolTaskExecutor의 core 8, 큐 무제한)
- PROJECT-047: 해설에 HikariCP 대기 상한 "connectionTimeout(기본 30초)" 명시. 스레드 상태가 TIMED_WAITING(parking)이라는 기존 주장은 맞음. getConnection→ConcurrentBag.borrow→poll(timeout)→LockSupport.parkNanos 순서이고, 기본값은 HikariCP README 기준 connectionTimeout 30000ms, maximumPoolSize 10

## 검증 결과 문제없음
- PROJECT-028: JDK 24(JEP 491)에서 synchronized 피닝이 대부분 해소된 것 맞음. jdk.tracePinnedThreads는 JDK 21 기준 유효
- PROJECT-029: Spring Boot 3은 Java 17 이상과 jakarta 네임스페이스, Hibernate 6을 쓰는 것 맞음
- PROJECT-045: UUID v4 무작위 122비트, randomUUID가 SecureRandom을 쓰는 것 맞음
- PROJECT-040: Lighthouse 성능 점수는 지표(LCP 등)로 계산되고 진단 항목은 점수에 직접 반영되지 않는 것 맞음

## 길이 편향만 수정한 문항
- 20문항(PROJECT-001~020) 선택지를 재작성함. 정답을 조금 줄이고 오답은 같은 1인칭 답변 형식으로 늘렸다. 정답이 유일하게 가장 긴 비율: 65% → 23%
- 키워드 누락: 원래 0건, 지금도 0건

## react.json 사실 검증 로그 (48문항)
- REACT-031: 정답 선택지·해설이 "revalidateTag로 즉시 무효화"라고 했음 → Next.js 16부터 revalidateTag는 cacheLife 프로필(예: 'max')을 두 번째 인자로 받아 stale-while-revalidate로 동작하고, Server Action의 즉시 반영은 updateTag를 쓴다는 설명으로 수정. 정답은 "on-demand 무효화"로 일반화 (근거: https://nextjs.org/docs/app/api-reference/functions/revalidateTag)
- REACT-035: LCP 이미지 우선 로딩을 `priority`로만 설명 → Next.js 16에서 priority는 deprecated되고 preload로 대체됐으며 loading="eager"/fetchPriority="high"도 쓸 수 있다는 내용 추가 (근거: next/image 문서)
- REACT-033: "'use cache' 같은 방식이 도입되고 있다"(모호) → "Next.js 16에서 'use cache' 기반 Cache Components 도입"으로 명확화. 14까지 기본 캐시 / 15부터 기본 비캐시라는 내용은 맞아서 유지
- REACT-027: App Router에서는 서버 컴포넌트에서 next/dynamic의 ssr:false를 쓸 수 없음 → "클라이언트 컴포넌트 안에서 ssr:false로 불러온다"로 수정
- REACT-023: "에러 바운더리는 클래스로만 만들 수 있다" → "React 자체 API로는"으로 범위를 좁힘 (react-error-boundary 같은 라이브러리가 감싸 쓰는 방식이 있으므로)
- 확인 결과 맞아서 유지: React Compiler 1.0 출시(2025-10-07), React 19 기능(Actions·useActionState·useOptimistic·use·ref를 prop으로 전달), StrictMode가 개발 모드에서만 이펙트를 setup→cleanup→setup으로 한 번 더 실행하는 동작, TanStack Query v5 기본값(staleTime 0, gcTime 5분), Fiber 도입 버전(React 16)
- 선택지 길이 편향 수정: 29문항 (REACT-001~029; REACT-031 정답 문구 포함). 정답이 유일하게 가장 긴 문항 60% → 14%
- 키워드 보정: 1문항 (REACT-007 modelAnswer에 "고유하고 안정적인 id" 추가)

## security.json 사실 검증 로그 (41문항 검토)

- SECURITY-004: 질문의 csrf().disable() (Spring Security 6.1에서 deprecated, 7에서 제거) → csrf(csrf -> csrf.disable()) 람다 DSL 표기
- SECURITY-006: "OWASP는 Argon2id를 우선 권장하기도" → OWASP Password Storage Cheat Sheet 순서 명시: Argon2id → scrypt → bcrypt(레거시) → PBKDF2(FIPS) (https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- SECURITY-010: 프리플라이트 조건이 "JSON 요청이나 Authorization 헤더"로만 서술 → GET/HEAD/POST 외 메서드, application/json 등 비단순 Content-Type, 커스텀 헤더 등 단순 요청 조건을 벗어나는 경우로 정정 (Fetch 표준 CORS)
- SECURITY-031: "OAuth 2.1 초안에서는 기밀 클라이언트에도 PKCE를 권장" → RFC 9700(2025)은 공개 클라이언트 PKCE 필수·기밀 클라이언트 권장, OAuth 2.1은 2026-12 기준 아직 IETF 초안(draft-ietf-oauth-v2-1)으로 모든 클라이언트에 PKCE 요구 방향 (https://www.rfc-editor.org/rfc/rfc9700, https://datatracker.ietf.org/doc/draft-ietf-oauth-v2-1/)
- SECURITY-034: startsWith 검사를 "문자열이 아닌 Path의 startsWith"로 명시 (String.startsWith는 /base vs /base2 오판)
- SECURITY-037: 주민등록번호는 법령 근거가 있을 때만 처리 가능하다는 전제 추가 (개인정보 보호법 제24조의2)

검증 결과 이상 없음(유지): SameSite/HttpOnly/Secure 설명, JWT 구조(JWS, alg=none·알고리즘 혼동), Spring Security changeSessionId 기본값, 와일드카드 origin + credentials 불가, 429 + Retry-After, OWASP Top 10 2025(A01 Broken Access Control, SSRF A01 편입, A03 Software Supply Chain Failures), OWASP LLM01 Prompt Injection, OWASP API BOLA/BFLA, TOTP RFC 6238, TLS 1.3 RSA 키 교환 제거, 봉투 암호화, Actuator 기본 노출(health).

길이 편향/키워드 전용 수정: 32문항 선택지 재작성 — 정답이 유일 최장인 비율 78% → 7%; 키워드 누락 해소 2문항(SECURITY-025 "허용 목록" 문구, SECURITY-034 정규화 시 빈 문자열이 되는 "../" 키워드를 "상위 경로/디렉터리 밖/폴더 밖"으로 교체 + 모범답안에 "상위 경로" 추가).

## spring.json 사실 검증 로그 (45문항 전수 확인)

- SPRING-004: EXP "스프링 AOP는 public 메서드 실행 조인포인트만 지원" → 메서드 실행 조인포인트만 지원, private·내부 호출 미적용, JDK 프록시는 인터페이스 public 메서드 / CGLIB은 protected·패키지 메서드까지 가로챌 수 있음 (Spring AOP 레퍼런스 "Spring AOP capabilities")
- SPRING-007: 오답 "REQUIRED에서 내부 메서드가 예외… catch하면 정상 커밋"이 내부 메서드가 비트랜잭션일 땐 실제로 커밋되어 애매 → "REQUIRED로 참여한 내부 @Transactional 메서드가 롤백 대상 예외를…"로 한정 (rollback-only 규칙)
- SPRING-013: ProblemDetail 근거 "RFC 7807" → "RFC 7807(현재는 RFC 9457로 개정)" (RFC 9457이 7807을 대체)
- SPRING-022: "스프링 부트는 ThreadPoolTaskExecutor를 기본 실행기로 등록" → 가상 스레드를 켜지 않은 기본 설정 한정으로 명시 (부트 3.2+ spring.threads.virtual.enabled 시 SimpleAsyncTaskExecutor)
- SPRING-027: MA "@Async와 함께 별도 스레드의 새 트랜잭션에서 처리" + "6.1부터 … 막아 주기도" → 6.1부터는 @Async를 함께 써도 REQUIRES_NEW/NOT_SUPPORTED가 아닌 @Transactional이면 리스너 등록 시 IllegalStateException(BEFORE_COMMIT 제외, 클래스 레벨 @Transactional도 해당)으로 정정하고 EXP에도 추가 (RestrictedTransactionalEventListenerFactory 소스, @since 6.1)
- SPRING-029: "기본 스케줄러 풀 크기 1" → 가상 스레드 비활성 기본 설정 기준임을 명시 (가상 스레드 활성 시 SimpleAsyncTaskScheduler)
- SPRING-030: "스프링 팀도 앞으로 deprecated할 계획" (모호) → 프레임워크 7.0(2025.11)에 deprecation 의향 공지, 7.1에서 @Deprecated(제거 예정) 표시, 8.0에서 제거 예정으로 구체화. 7.1 GA 여부는 확인 못 해서 "일정을 밝혔다"로만 표현. 정답 선택지는 "deprecation이 예고된 유지보수 모드"로 (spring.io 블로그 "The state of HTTP clients in Spring", 2025-09-30)
- 확인 결과 문제없음: SPRING-002/025 부트 2.6 순환 참조 기본 금지, SPRING-011 부트 3.0 spring.factories 자동 설정 등록 제거, SPRING-014/026 WebSecurityConfigurerAdapter 5.7 deprecated·6.0 제거, SPRING-016 2.3부터 starter-validation 분리, SPRING-018 @MockBean 3.4 deprecated → @MockitoBean, SPRING-031 HTTP 기본 노출은 health만, RestClient 6.1/부트 3.2

선택지 길이 편향만 손본 문항: 33개(SPRING-001~033의 선택지 재작성; 오답은 구체적이지만 틀린 메커니즘으로 길이를 늘리고 정답은 줄임). 키워드만 손본 문항: 3개(SPRING-013/021/027 modelAnswer에 키워드 문구 추가).
길이 편향: 73%(33/45) → 20%(9/45).

## typescript.json 사실 검증 로그 (26문항)
- TYPESCRIPT-001: "Vite 개발 서버가 쓰는 esbuild" → "esbuild(Vite 8부터는 Oxc)"로 수정 (https://vite.dev/blog/announcing-vite8)
- TYPESCRIPT-021: "target은 덜 구체적인 타입" 일반화 → @types/react에서 MouseEvent 등의 target은 EventTarget이지만 ChangeEvent는 target도 요소 타입(EventTarget & T)으로 정의됨을 명시
- TYPESCRIPT-018: paths는 출력 경로를 고치지 않으므로 번들러 alias 또는 tsconfig paths 읽기 설정 필요로 보강. 오답의 "ES5"(TS 6.0에서 deprecated) 표현을 "낮은 버전"으로 일반화
- TYPESCRIPT-015: vite-env.d.ts 외에 tsconfig의 vite/client 타입 참조 방식도 병기(최신 템플릿 반영)
- 버전 주장 검증: 템플릿 리터럴 타입 4.1 정확. satisfies/const 타입 매개변수/데코레이터/using 버전 언급은 이 파일에 없음
- 길이 편향: 수정 불필요 (3% 유지)
- 키워드 수정: 0문항

## web.json 사실 검증 로그 (37문항 검토)

- WEB-001: modelAnswer 예시 불일치("결제 승인처럼 … POST /orders/{id}/cancel") → "주문 취소처럼 … 하위 경로로" (예시와 설명 일치)
- WEB-007: "크롬은 SameSite를 안 쓰면 Lax" 단정 → 크롬 계열만 Lax 기본, 파이어폭스·사파리는 다르므로 명시 지정 권장 (MDN/브라우저 동작); choiceExplanation에도 동일 보완
- WEB-013: "스레드가 다 차면 새 연결은 accept-count 대기열에 쌓인다" → 스레드 고갈 시에도 max-connections(기본 8192)까지 연결을 받아 대기, 그 이후 accept-count(기본 100) OS 백로그 (Spring Boot server.tomcat 기본값); choiceExplanation 보완
- WEB-015: SSE "재연결도 브라우저가 해 준다" → EventSource 사용 시에 한정, EventSource는 GET만 가능해 POST 질문이면 fetch 스트림을 쓰는 경우가 많다는 점 추가 (WHATWG EventSource)
- WEB-017: PKCE를 공개 클라이언트 전용처럼 서술 → RFC 9700(OAuth 2.0 Security BCP)이 기밀 클라이언트에도 PKCE를 권장한다고 보완 (https://www.rfc-editor.org/rfc/rfc9700)
- WEB-023: "토스페이먼츠 … 결제 취소 요청에 이 헤더 지원" 과도한 특정 → "Stripe나 토스페이먼츠 같은 결제 API도 POST 요청에 멱등 키 헤더 지원", Idempotency-Key는 IETF 표준화 진행 중인 관례 헤더임을 명시
- WEB-026: CLS 기준 "0.1 미만" → "0.1 이하" (web.dev: good CLS ≤ 0.1)
- WEB-030: "새 서비스 워커는 기존 탭이 모두 닫혀야 활성화" 단정 → "기본적으로", skipWaiting으로 즉시 활성화 가능함을 추가 (modelAnswer, choiceExplanation)
- WEB-031: "Vite는 개발 중에 esbuild로 변환" → Vite 7까지는 esbuild, 2026년 3월 Vite 8부터 Oxc로 변환 (https://vite.dev/guide/migration)

검증 결과 이상 없음(유지): HTTP 상태 코드 의미(401/403/409/422/502/503/504, 301/302/307/308), 멱등성, Cache-Control no-cache/no-store, multipart 기본 1MB/10MB, Tomcat threads.max 200, HikariCP 기본 10, INP의 FID 대체(2024)·LCP 2.5s·INP 200ms, ALB/Nginx 유휴 타임아웃 60초, RFC 9457, Implicit 비권장(RFC 9700).

길이 편향/키워드 전용 수정: 32문항 선택지 재작성(정답 축약·오답 구체화) — 정답이 유일 최장인 비율 81% → 21%; 키워드 누락 해소 2문항(WEB-018 "비즈니스 규칙" 문구 추가, WEB-023 "멱등"/"저장된 응답" 문구 추가).

