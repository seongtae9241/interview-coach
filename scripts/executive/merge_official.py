"""ext_official_user.json 의 출처를 sources.json 에 넣는다 (같은 id는 덮어쓴다). 커버리지 기록도 합친다."""
import json, sys
ext, src = sys.argv[1], sys.argv[2]
e = json.load(open(ext)); s = json.load(open(src))
new = {x["id"]: x for x in e["sources"]}
s["sources"] = [x for x in s["sources"] if x["id"] not in new] + list(new.values())
cov = [c for c in s.get("coverage", []) if c.get("origin") != "official_user"]
s["coverage"] = cov + [dict(c, origin="official_user", fromFile="ext_official_user.json") for c in e.get("coverage", [])]
json.dump(s, open(src, "w"), ensure_ascii=False, indent=1)
print(len(s["sources"]), "sources,", len(s["coverage"]), "coverage rows")
