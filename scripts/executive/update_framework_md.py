"""framework.json 의 근거·행동 수준 참고·채점 원칙·편향을 INTERVIEW_EVALUATION_FRAMEWORK.md 에 반영한다 (해당 부분만 다시 씀)."""
import json, re, sys
fw, md = sys.argv[1], sys.argv[2]
f = json.load(open(fw)); s = open(md).read()
s = re.sub(r"\n\*\*행동 수준 참고[^\n]*\n.*?(?=\n## )", "\n", s, flags=re.S)
for c in f["competencies"]:
    i = s.find(f"## {c['code']} — "); j = s.find("\n## ", i + 1)
    block = re.sub(r"- 근거: .*", "- 근거: " + ", ".join(c["sourceIds"]), s[i:j]).rstrip("\n") + "\n"
    refs = c.get("behaviorReferences") or []
    if refs:
        add = ["", "**행동 수준 참고 (OPM, 점수 척도 아님)**", ""]
        for r in refs:
            add.append(f"- {r['competency']}: {r['definition']}")
            add += [f"  - {k}: {v}" for k, v in sorted(r["levels"].items())]
        add.append(f"- 주의: {refs[0]['caveat']}")
        block += "\n".join(add) + "\n"
    s = s[:i] + block + "\n" + s[j + 1:]
i = s.find("## 채점 원칙")
s = s[:i] + "## 채점 원칙\n\n" + "\n".join("- " + p for p in f["scoringPrinciples"]) + "\n\n## 피해야 할 편향\n\n" + "\n".join("- " + b for b in f["biasesToAvoid"]) + "\n"
open(md, "w").write(s)
print("ok")
