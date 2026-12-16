"""ext_company.json(+ext_reviews.json 있으면) 회사 프로필 → backend executive/company_profiles.json"""
import json, os, sys
base = sys.argv[1]
out = sys.argv[2]
ALIASES = {
    "삼성전자": ["삼성", "Samsung Electronics", "삼성전자 DS", "삼성전자 DX"],
    "SK하이닉스": ["하이닉스", "SK hynix"],
    "LG전자": ["LG Electronics"],
    "현대자동차": ["현대차", "Hyundai Motor"],
    "네이버": ["NAVER", "네이버클라우드"],
    "카카오": ["Kakao"],
    "쿠팡": ["Coupang"],
    "비바리퍼블리카(토스)": ["토스", "비바리퍼블리카", "Toss"],
    "우아한형제들(배달의민족)": ["우아한형제들", "배달의민족", "배민"],
    "CJ올리브네트웍스": ["CJ 올리브네트웍스", "CJ OliveNetworks"],
    "KT": ["케이티"],
    "LG CNS": ["엘지씨엔에스"],
    "삼성SDS": ["삼성 SDS", "Samsung SDS"],
    "케이사인(KSign)": ["케이사인", "KSign", "KSIGN"],
}
d = json.load(open(os.path.join(base, "ext_company.json")))
profiles = []
for p in d["companyProfiles"]:
    def fact(x, text):
        return {"fact": text, "sourceIds": x.get("sourceIds", []), "applicability": (x.get("asOf") or "") }
    official = [fact(x, f"{x['item']}: {x['content']}") for x in p.get("officialFacts", [])]
    reported = [fact(x, x["content"]) for x in p.get("reportedInterviewFacts", [])]
    for r in reported:
        r["applicability"] = ("후기 기반, " + r["applicability"]).strip(", ") + " — 개인 경험이며 회사 공식 면접 방식이 아님"
    hyps = [{"fact": f"{x['point']} (근거: {x.get('basis','')})", "sourceIds": [], "applicability": "가설: 공식 자료에서 추론"} for x in p.get("derivedVerificationPoints", [])]
    eq = [q["question"] for q in p.get("expectedQuestions", [])]
    profiles.append({
        "company": p["company"],
        "aliases": ALIASES.get(p["company"], []),
        "officialFacts": official,
        "reportedInterviewFacts": reported,
        "hypotheses": hyps,
        "expectedQuestions": eq,
        "dataQuality": p.get("dataQuality", ""),
        "lastVerified": "2026-12-16",
    })
# ext_reviews: 회사 이름이 나오는 후기 발견과 OBSERVED 질문을 해당 회사 프로필에 덧붙인다 (후기임을 명시)
rp = os.path.join(base, "ext_reviews.json")
if os.path.exists(rp):
    r = json.load(open(rp))
    for prof in profiles:
        names = [prof["company"].split("(")[0]] + prof["aliases"]
        names = [n for n in names if len(n) >= 2]
        for f in r["findings"]:
            if f["kind"] != "REVIEW_REPORT":
                continue
            if any(n in f["claim"] for n in names):
                prof["reportedInterviewFacts"].append({"fact": f["claim"], "sourceIds": f["sourceIds"],
                    "applicability": (f.get("applicability") or "") + " — 개인 후기 종합, 회사 공식 방식 아님"})
        qs = [q for q in r["questions"] if q.get("observedOrExpected", "").startswith("OBSERVED") and q.get("company")
              and any(n in q["company"] for n in names)]
        if qs:
            prof["reportedInterviewFacts"].append({"fact": "후기에 실제로 나왔다고 보고된 질문: " + " / ".join(q["question"] for q in qs[:6]),
                "sourceIds": sorted({s for q in qs[:6] for s in q.get("sourceIds", [])}),
                "applicability": "개인 후기 (연도·부문 다양), 회사 공식 질문 목록 아님"})
# ext_official_user: 사용자가 공식 페이지에서 확인해 준 내용. 같은 항목의 검색 스니펫 사실은 빼고 공식 원문으로 바꾼다
op = os.path.join(base, "ext_official_user.json")
if os.path.exists(op):
    for ov in json.load(open(op)).get("profileOverrides", []):
        prof = next((x for x in profiles if x["company"] == ov["company"]), None)
        if prof is None:
            print("override: no profile", ov["company"])
            continue
        drop = set(ov.get("dropSourceIds", []))
        prof["officialFacts"] = [f for f in prof["officialFacts"] if not (set(f["sourceIds"]) & drop)]
        prof["officialFacts"] = ov["officialFacts"] + prof["officialFacts"]
        prof["hypotheses"] = ov.get("hypotheses", []) + prof["hypotheses"]
json.dump({"version": "2026-12-16",
           "notice": "officialFacts=공식 자료(applicability에 확인 수준 표기: 공식 원문 또는 검색 스니펫), reportedInterviewFacts=개인 후기(일반화 금지), hypotheses=추론. 근거는 sources.json",
           "profiles": profiles}, open(out, "w"), ensure_ascii=False, indent=1)
print(len(profiles), "profiles")
