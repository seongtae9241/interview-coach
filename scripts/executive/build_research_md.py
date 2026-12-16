"""조사 결과(JSON)로 docs/executive/EXECUTIVE_INTERVIEW_RESEARCH.md 를 만든다.
원문 자막·본문은 넣지 않고, 출처 ID·요약·커버리지 기록만 넣는다."""
import json, os, sys, collections

base, out = sys.argv[1], sys.argv[2]
J = lambda n: json.load(open(os.path.join(base, n)))
import glob
videos = [v for f in sorted(glob.glob(os.path.join(base, "vout_*.json"))) for v in json.load(open(f))["videos"]]
analyzed = {v["videoId"] for v in videos}
# 처음 봇 확인으로 막혔던 영상 중 다시 시도해 자막을 받은 것과 아직 못 받은 것
first_blocked = [l.strip() for l in open(os.path.join(base, "nosubs2.txt")) if l.strip()]
recovered = [b for b in first_blocked if b in analyzed]
blocked = [b for b in first_blocked if b not in analyzed]
EXT = [("ext_academic.json", "학술·구조화 면접 연구"), ("ext_company.json", "회사별 공식 자료·인재상"),
       ("ext_exec_voices.json", "임원·인사담당자 발언"), ("ext_overseas.json", "해외 임원/리더십 면접"),
       ("ext_reviews.json", "국내 면접 후기 커뮤니티"),
       ("ext_official_user.json", "공식 원문 확인 (사용자 확인, 2026-12-16)")]
ext = {n: J(n) for n, _ in EXT}

def cell(x):
    if isinstance(x, list):
        x = ", ".join(str(i) for i in x)
    return str(x if x is not None else "").replace("|", "/").replace("\n", " ")[:220]

L = []
w = L.append
w("# 임원 면접 조사 보고서 (EXECUTIVE_INTERVIEW_RESEARCH)\n")
w("> 이 문서는 `scripts/`의 생성 스크립트로 조사 결과 JSON에서 만들었습니다. 원문 자막·기사 본문은 저작권 때문에 저장소에 넣지 않았고, "
  "출처 URL·시점·짧은 요약만 남겼습니다. 질문 DB(`questions.json`)와 출처 목록(`sources.json`)은 "
  "`backend/src/main/resources/executive/`에 있습니다.\n")

w("## 1. 조사 범위와 한계 (먼저 읽어 주세요)\n")
acc = collections.Counter(s.get("accessLevel") for d in ext.values() for s in d["sources"])
w(f"- **유튜브 영상**: 받은 링크 70개(중복 1개 제외) 중 **{len(videos)}개**를 자동 생성 자막으로 분석했습니다. "
  + (f"처음 시도 때 YouTube 봇 확인 화면으로 막혔던 {len(first_blocked)}개 중 {len(recovered)}개는 2026-12-16 다시 시도해 같은 방식(로그인·쿠키·우회 없음)으로 자막을 받았습니다. " if recovered else "")
  + (f"**{len(blocked)}개**는 여전히 자막을 받지 못했고 분석한 것처럼 쓰지 않았습니다." if blocked else "분석하지 못한 영상은 없습니다."))
w("- 영상 분석은 **자막(말)만** 근거입니다. 표정·자세 같은 비언어 요소는 화면을 본 것이 아니라 화자가 말로 언급한 내용만 기록했습니다.")
w(f"- **웹 자료**: 출처 {sum(len(d['sources']) for d in ext.values())}건. 접근 수준 분포: "
  + ", ".join(f"{k} {v}건" for k, v in acc.most_common()) + ".")
w("- 이 세션의 네트워크 허용 목록 때문에 대부분 사이트의 본문(WebFetch)을 열 수 없었고, 공유 검색 한도(약 200회)도 소진했습니다. "
  "따라서 웹 자료는 거의 모두 **검색 결과 스니펫 수준**이며 원문 대조가 필요합니다.")
w("- 로그인·유료·접근 통제가 걸린 자료(블라인드 댓글, 잡플래닛 프리미엄 후기, 유료 논문 등)는 열지 않았습니다. 대신 공개 스니펫·공식 자료·다른 출처로 보완했고, 못 채운 부분은 아래 '추가 조사 필요'에 남겼습니다.")
w("- **공식 원문 추가 확인 (2026-12-16)**: 사용자가 공식 페이지를 직접 열어 Hyundai Way, 쿠팡·Amazon 리더십 원칙, Sackett 외(2022) 비교표, OPM 구조화 면접·리더십 숙련도, Google re:Work 가이드, LG Way·LG전자 인재상, 삼성전자 핵심가치·인재상을 확인해 전달했습니다. 출처 ID는 `S-off-`로 시작하고 접근 수준은 `OFFICIAL_USER_REPORTED`입니다. 그 뒤 해당 사이트를 허용한 별도 세션에서 원문을 직접 열어 대조했습니다. 현대차 Hyundai Way, OPM 구조화 면접·리더십 숙련도(PDF), Google re:Work, LG Way·LG전자 인재상, 삼성전자 핵심가치는 **원문과 일치**합니다(접근 수준 `FULL_TEXT`). 쿠팡·Annual Reviews는 Cloudflare 확인 화면, Amazon은 다른 도메인으로 이동해 열지 못했고 우회하지 않았습니다. 이 셋과 삼성전자 DX 인재상(주소 미전달)은 **사용자 확인만** 된 상태입니다(`OFFICIAL_USER_REPORTED`).")
w("- 개인 후기는 한 사람의 경험입니다. 회사 전체 방식으로 일반화하지 않았고, 회사 프로필에서는 '개인 후기 종합, 회사 공식 방식 아님'으로 표시했습니다.\n")

w("## 2. 영상 분석 요약\n")
use = collections.Counter(v.get("usefulness") for v in videos)
w("유용도 분포: " + ", ".join(f"{k} {v}개" for k, v in use.most_common()) + "\n")
w("| 영상 ID | 제목 | 채널 | 유용도 | 질문 수 | 주장 수 |")
w("|---|---|---|---|---|---|")
for v in sorted(videos, key=lambda v: str(v.get("usefulness"))):
    w(f"| YT-{v['videoId']} | {cell(v.get('title'))[:60]} | {cell(v.get('channel'))[:20]} | {cell(v.get('usefulness'))} | "
      f"{len(v.get('questions') or [])} | {len(v.get('notableClaims') or [])} |")
if blocked:
    w("\n자막을 받지 못한 영상(분석하지 않음): " + ", ".join(f"`{b}`" for b in blocked) + "\n")

w("## 3. 출처 유형별 핵심 발견\n")
for n, label in EXT:
    d = ext[n]
    kinds = collections.Counter(f.get("kind") for f in d["findings"])
    w(f"### 3.{EXT.index((n, label)) + 1} {label}\n")
    w(f"출처 {len(d['sources'])}건 · 발견 {len(d['findings'])}건 (" + ", ".join(f"{k} {c}" for k, c in kinds.most_common()) + f") · 질문 {len(d.get('questions', []))}건\n")
    for f in d["findings"][:12]:
        w(f"- [{f.get('kind')}] {cell(f.get('claim'))} — 출처 {cell(f.get('sourceIds'))}" +
          (f" · 적용 범위: {cell(f.get('applicability'))}" if f.get("applicability") else ""))
    if len(d["findings"]) > 12:
        w(f"- … 외 {len(d['findings']) - 12}건 (원본 JSON 참고)")
    w("")

w("## 4. 상충하는 내용 (양쪽 모두 남김)\n")
conf = [f for d in ext.values() for f in d["findings"]
        if any(k in (f.get("claim", "") + f.get("applicability", "") + f.get("topic", "")) for k in ("상충", "엇갈", "상반", "conflict", "기준이 없다"))]
for f in conf:
    w(f"- {cell(f.get('claim'))} — 출처 {cell(f.get('sourceIds'))}")
if not conf:
    w("- 자동 추출된 상충 항목 없음")
vc = os.path.join(base, "video_conflicts.json")
if os.path.exists(vc):
    w("\n영상끼리, 또는 영상과 다른 자료 사이에서 엇갈리는 내용 (시뮬레이터는 어느 한쪽으로 단정하지 않는다):\n")
    for c in json.load(open(vc)):
        w(f"- **{c['topic']}**: {c['a']} ({', '.join(c['aIds'])}) ↔ {c['b']}" + (f" ({', '.join(c['bIds'])})" if c['bIds'] else ""))
w("")

w("## 5. 사이트별 조사 기록\n")
w("| 사이트 | 주제 | 검색어 | 찾음 | 얻은 내용 | 원문 접근 | 제한 | 대체 출처 | 추가 조사 필요 |")
w("|---|---|---|---|---|---|---|---|---|")
for n, _ in EXT:
    for c in ext[n].get("coverage", []):
        w("| " + " | ".join(cell(c.get(k)) for k in ("site", "topics", "queries", "found", "contentObtained",
                                                   "fullTextAccessible", "restricted", "alternateSources", "needsMoreResearch")) + " |")
w("")

w("## 6. 열지 못한 자료\n")
for n, _ in EXT:
    for x in ext[n].get("notAccessible", []):
        w(f"- {cell(x.get('what'))} — {cell(x.get('why'))}")
w("")

w("## 7. 추가 조사 필요 / 제안\n")
seen = set()
for n, _ in EXT:
    for g in ext[n].get("gapsAndSuggestions", []):
        if g not in seen:
            seen.add(g)
            w(f"- {g}")
w("")
open(out, "w").write("\n".join(L))
print("written", len(L), "lines")
