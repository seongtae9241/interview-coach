#!/usr/bin/env python3
"""Build the executive-interview knowledge base (questions.json, sources.json).

Run: python3 -I build_kb.py
Inputs (same directory as this script): vout_*.json (vout_1..vout_7 so far; any number), ext_*.json
(any number, re-globbed on every run), kb_spec.json (curated, hand-merged question list), nosubs2.txt,
video_index.tsv. Outputs go to the backend resources folder. framework.json,
follow_up_rules.json and company_profiles.json there are only read (citation check).
Side reports: kb_unmapped.txt, kb_followups.txt (scratch only).
Exit code 1 if any validation error.
"""
import collections
import glob
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
# 입력(조사 중간 결과 JSON)은 이 스크립트와 같은 폴더에 둔다. 출력은 KB_OUT 환경 변수, 없으면 저장소의 리소스 폴더
OUT = os.environ.get("KB_OUT") or os.path.join(HERE, "..", "..", "backend", "src", "main", "resources", "executive")
VERSION = "2026-12-16"
ACCESSED = "2026-12-16"

TYPES = ["SELF_INTRO", "MOTIVATION", "COMPANY_INDUSTRY", "JOB_EXPERTISE", "ACHIEVEMENT",
         "TEAMWORK", "CONFLICT", "RESPONSIBILITY_INITIATIVE", "FAILURE_CRISIS",
         "VALUES_ETHICS", "SELF_AWARENESS", "TURNOVER", "LONG_TERM_GOAL", "PRESSURE",
         "UNEXPECTED", "CLOSING"]
PREFIX = dict(zip(TYPES, ["SELF", "MOT", "COM", "JOB", "ACH", "TEAM", "CONF", "RESP", "FAIL",
                          "VAL", "SELFAW", "TURN", "LONG", "PRES", "UNEX", "CLOSE"]))
COMPETENCIES = {"LOGIC", "EVIDENCE", "JOB_FIT", "ORG_FIT", "COMMITMENT", "OWNERSHIP",
                "RESILIENCE", "INTEGRITY", "GROWTH"}
MIN_PER_TYPE = {t: 4 for t in TYPES}
MIN_PER_TYPE["SELF_INTRO"] = 2
MIN_PER_TYPE["CLOSING"] = 2
NOT_ANALYZED_REASON = "YouTube 봇 확인 요구로 자막을 받지 못해 분석하지 않음"
UNCLEAR_BG = ["밝히지 않", "언급 없", "확인되지 않", "명시되지 않", "명시 없", "불명확"]

errors, warnings = [], []


def err(msg):
    errors.append(msg)


def warn(msg):
    warnings.append(msg)


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


# ---------------------------------------------------------------- videos
videos = {}
for path in sorted(glob.glob(os.path.join(HERE, "vout_*.json"))):
    data = load(path)
    for v in (data["videos"] if isinstance(data, dict) else data):
        videos[v["videoId"]] = v

# per-video ts index: ts -> list of (section, item)
QUESTION_LIKE = ("questions",)
SECTIONS = ["questions", "notableClaims", "evaluationPurposes", "interviewerStrategies",
            "answerCriteria", "nonverbalMentions"]
vts = {}
for vid, v in videos.items():
    idx = collections.defaultdict(list)
    for sec in SECTIONS:
        for item in v.get(sec) or []:
            idx[item.get("ts")].append((sec, item))
    vts[vid] = idx

# ---------------------------------------------------------------- ext files
ext = {}  # stem -> data
for path in sorted(glob.glob(os.path.join(HERE, "ext_*.json"))):
    stem = os.path.basename(path)[4:-5]
    try:
        ext[stem] = load(path)
    except json.JSONDecodeError as e:
        err(f"{os.path.basename(path)}: JSON parse error: {e}")

s_sources, s_origin, dup_ids = {}, {}, []
for stem, d in ext.items():
    for s in d.get("sources", []):
        if s["id"] in s_sources:
            dup_ids.append((s["id"], s_origin[s["id"]], stem))
            continue
        s_sources[s["id"]] = s
        s_origin[s["id"]] = stem


def canon_s(sid):
    seen = set()
    while sid in s_sources and s_sources[sid].get("duplicateOf") and sid not in seen:
        seen.add(sid)
        sid = s_sources[sid]["duplicateOf"]
    return sid


ext_q = {}  # "stem#i" -> question
for stem, d in ext.items():
    for i, q in enumerate(d.get("questions", [])):
        ext_q[f"{stem}#{i}"] = q

# ---------------------------------------------------------------- spec
spec = load(os.path.join(HERE, "kb_spec.json"))
drops = spec.get("drops", [])
dropped_refs = {d["ref"] for d in drops}

YT_RE = re.compile(r"^YT-([\w-]{11})@(\d\d:\d\d)$")
COUNTING_SECTIONS = {"questions", "interviewerStrategies"}
COUNTING_KINDS = {"ANECDOTE"}


def resolve_yt(ref):
    m = YT_RE.match(ref)
    if not m:
        err(f"bad YT ref format: {ref}")
        return None, None, []
    vid, ts = m.groups()
    if vid not in videos:
        err(f"YT ref to unknown/unanalysed video: {ref}")
        return vid, ts, []
    hits = vts[vid].get(ts, [])
    if not hits:
        err(f"YT ref ts not found in analysis of {vid}: {ref}")
    return vid, ts, hits


def norm_text(s):
    return re.sub(r"[\s\W_]+", "", s or "")


def bigrams(s):
    s = norm_text(s)
    return {s[i:i + 2] for i in range(len(s) - 1)}


def jaccard(a, b):
    a, b = bigrams(a), bigrams(b)
    return len(a & b) / len(a | b) if a and b else 0.0


questions = []
used_xq = collections.Counter()
counters = collections.Counter()
for n, sq in enumerate(spec["questions"]):
    t = sq["t"]
    if t not in PREFIX:
        err(f"spec #{n}: unknown type {t}")
        continue
    refs = list(dict.fromkeys(sq.get("s", [])))
    xrefs = list(dict.fromkeys(sq.get("x", [])))
    source_ids, groups, observed, anecdote = [], set(), False, False
    for r in refs:
        if r.startswith("YT-"):
            vid, ts, hits = resolve_yt(r)
            source_ids.append(r)
            for sec, item in hits:
                if sec == "questions" and item.get("observedOrExpected") == "OBSERVED":
                    observed = True
                if sec == "notableClaims" and item.get("kind") == "ANECDOTE":
                    anecdote = True
                if sec in COUNTING_SECTIONS or (sec == "notableClaims" and item.get("kind") in COUNTING_KINDS | {"B_QUESTION"}):
                    groups.add("CH:" + (videos[vid].get("channel") or vid))
        elif r.startswith("S-"):
            if r not in s_sources:
                err(f"spec #{n}: unknown S source {r}")
            source_ids.append(r)
            groups.add("S:" + canon_s(r))
        else:
            err(f"spec #{n}: bad ref {r}")
    for x in xrefs:
        q = ext_q.get(x)
        if q is None:
            err(f"spec #{n}: unknown ext question ref {x}")
            continue
        used_xq[x] += 1
        if q.get("type") == "FOLLOW_UP":
            err(f"spec #{n}: FOLLOW_UP probe {x} must not be a main question")
        if q.get("observedOrExpected") == "OBSERVED":
            observed = True
        sids = q.get("sourceIds") or []
        for sid in sids:
            if sid not in s_sources:
                err(f"{x}: cites unknown source {sid}")
        source_ids.extend(sids)
        if sids:
            groups.add("S:" + canon_s(sids[0]))
    if sq.get("o"):
        if not (anecdote or observed):
            err(f"spec #{n}: forced OBSERVED without anecdote/observed evidence")
        observed = True
    source_ids = list(dict.fromkeys(source_ids))
    if not source_ids:
        err(f"spec #{n}: no sourceIds")
    official = any(s_sources.get(s, {}).get("type") in ("OFFICIAL", "ACADEMIC")
                   for s in source_ids if s.startswith("S-"))
    if len(groups) >= 3 or official:
        rel = "HIGH"
    elif len(groups) == 2 or observed:
        rel = "MEDIUM"
    else:
        rel = "LOW"
    counters[t] += 1
    q = {
        "id": f"EXQ-{PREFIX[t]}-{counters[t]:03d}",
        "type": t,
        "question": sq["q"],
        "intent": sq["i"],
        "competencies": sq["c"],
        "expectedElements": sq.get("e", []),
        "goodSignals": sq.get("g", []),
        "redFlags": sq.get("r", []),
        "followUps": sq.get("f", []),
        "pressure": sq["p"],
        "evidenceLevel": "OBSERVED" if observed else "EXPECTED",
        "companies": sq.get("co", []),
        "sourceIds": source_ids,
        "reliability": rel,
    }
    if sq.get("rw"):
        q["rewrittenFromDiscriminatory"] = True
    q["_groups"] = len(groups)
    questions.append(q)

# ---------------------------------------------------------------- unreferenced ext questions
followups, unmapped, attached = [], [], []
for key, q in ext_q.items():
    if q.get("type") == "FOLLOW_UP":
        followups.append((key, q))
        continue
    if used_xq[key] or key in dropped_refs:
        continue
    cands = [(jaccard(q["question"], mq["question"]), mq) for mq in questions
             if mq["type"] == q.get("type")]
    best = max(cands, key=lambda c: c[0], default=(0, None))
    if best[1] is not None and best[0] >= 0.45 and q.get("type") in PREFIX:
        mq = best[1]
        for sid in q.get("sourceIds") or []:
            if sid not in mq["sourceIds"]:
                mq["sourceIds"].append(sid)
        if q.get("observedOrExpected") == "OBSERVED":
            mq["evidenceLevel"] = "OBSERVED"
        attached.append((key, mq["id"], round(best[0], 2)))
    else:
        unmapped.append((key, q, round(best[0], 2)))
        warn(f"unmapped ext question {key} ({q.get('type')}): {q['question']}")

# ---------------------------------------------------------------- validate questions
ids = [q["id"] for q in questions]
for i, c in collections.Counter(ids).items():
    if c > 1:
        err(f"duplicate id {i}")
for q in questions:
    if q["type"] not in TYPES:
        err(f"{q['id']}: bad type")
    bad = [c for c in q["competencies"] if c not in COMPETENCIES]
    if bad or not q["competencies"]:
        err(f"{q['id']}: bad competencies {q['competencies']}")
    if q["pressure"] not in (1, 2, 3):
        err(f"{q['id']}: bad pressure")
    if q["evidenceLevel"] not in ("OBSERVED", "EXPECTED"):
        err(f"{q['id']}: bad evidenceLevel")
    if q["reliability"] not in ("HIGH", "MEDIUM", "LOW"):
        err(f"{q['id']}: bad reliability")
    if q["type"] == "TURNOVER" and "경력직" not in q["intent"] and "신입" not in q["intent"] and "조기 퇴사" not in q["intent"]:
        warn(f"{q['id']}: TURNOVER without (경력직 대상) marker")
counts = collections.Counter(q["type"] for q in questions)
for t in TYPES:
    if counts[t] < MIN_PER_TYPE[t]:
        err(f"type {t}: {counts[t]} < {MIN_PER_TYPE[t]}")
if not (120 <= len(questions) <= 180):
    warn(f"total {len(questions)} outside 120-180")
first = next((q for q in questions if q["id"] == "EXQ-SELF-001"), None)
if not first or first["question"] != "간단하게 자기소개 부탁드립니다.":
    err("EXQ-SELF-001 must be the natural opener")

# ---------------------------------------------------------------- sources.json
not_analyzed_ids = [l.strip() for l in open(os.path.join(HERE, "nosubs2.txt"), encoding="utf-8") if l.strip()]
# a video listed in nosubs2.txt that has since been analysed (e.g. vout_7.json) is a source, not notAnalyzed
not_analyzed_ids = [v for v in not_analyzed_ids if v not in videos]
index = {}
for line in open(os.path.join(HERE, "video_index.tsv"), encoding="utf-8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 5:
        index[p[0]] = p


def iso(d):
    d = str(d or "")
    if re.match(r"^\d{8}$", d):
        return f"{d[:4]}-{d[4:6]}-{d[6:]}"
    return d or None


video_sources = []
for vid, v in videos.items():
    bg = v.get("speakerClaimedBackground") or ""
    unclear = (not bg.strip()) or any(k in bg for k in UNCLEAR_BG)
    rel = "LOW" if (v.get("usefulness") == "LOW" or unclear) else "MEDIUM"
    video_sources.append({
        "id": f"YT-{vid}", "type": "VIDEO", "title": v.get("title"),
        "url": f"https://www.youtube.com/watch?v={vid}", "channel": v.get("channel"),
        "publishedAt": iso(v.get("uploadDate")), "accessedAt": ACCESSED,
        "accessLevel": "AUTO_SUBTITLES_ONLY", "speakerClaimedBackground": bg,
        "format": v.get("format"), "usefulness": v.get("usefulness"), "reliability": rel,
        "notes": v.get("usefulnessReason") or "",
    })
not_analyzed = []
for vid in not_analyzed_ids:
    p = index.get(vid, [vid, "", "", "", ""])
    not_analyzed.append({"id": f"YT-{vid}", "title": p[3], "channel": p[4],
                         "url": f"https://www.youtube.com/watch?v={vid}",
                         "publishedAt": iso(p[5]) if len(p) > 5 else None,
                         "reason": NOT_ANALYZED_REASON})
coverage = []
for stem, d in ext.items():
    for c in d.get("coverage") or []:
        row = dict(c, fromFile=f"ext_{stem}.json")
        if stem == "official_user":
            # merge_official.py replaces rows with this origin; tagging them keeps
            # build_kb.py + merge_official.py idempotent (no duplicate coverage rows)
            row["origin"] = "official_user"
        coverage.append(row)
sources_doc = {"version": VERSION,
               "sources": video_sources + list(s_sources.values()),
               "notAnalyzed": not_analyzed,
               "coverage": coverage}

known = {s["id"] for s in sources_doc["sources"]}
for s in not_analyzed:
    if s["id"] in known:
        err(f"{s['id']} is both a source and notAnalyzed")
known_all = known | {s["id"] for s in not_analyzed}
for q in questions:
    for sid in q["sourceIds"]:
        base = sid.split("@")[0]
        if base not in known:
            err(f"{q['id']}: sourceId {sid} has no entry in sources.json")

# ---------------------------------------------------------------- citations in main-session files
CITE_YT = re.compile(r"\b(YT-[\w-]{11})(?:@\d\d:\d\d)?")
CITE_S = re.compile(r"\b(S-[A-Za-z0-9][\w.-]*[A-Za-z0-9])")
cited = collections.defaultdict(set)


def walk(o, fname):
    if isinstance(o, dict):
        for v in o.values():
            walk(v, fname)
    elif isinstance(o, list):
        for v in o:
            walk(v, fname)
    elif isinstance(o, str):
        for m in CITE_YT.finditer(o):
            cited[m.group(1)].add(fname)
        for m in CITE_S.finditer(o):
            cited[m.group(1)].add(fname)


for fname in ("framework.json", "follow_up_rules.json", "company_profiles.json"):
    p = os.path.join(OUT, fname)
    if os.path.exists(p):
        try:
            walk(load(p), fname)
        except json.JSONDecodeError as e:
            err(f"{fname}: JSON parse error {e}")
    else:
        warn(f"{fname} not found (citation check skipped)")
for cid, files in sorted(cited.items()):
    if cid not in known:
        if cid in known_all:
            warn(f"{cid} cited by {sorted(files)} is only in notAnalyzed")
        else:
            err(f"{cid} cited by {sorted(files)} missing from sources.json")

# ---------------------------------------------------------------- write
for q in questions:
    q.pop("_groups", None)
if not errors:
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, "questions.json"), "w", encoding="utf-8") as f:
        json.dump({"version": VERSION, "questions": questions}, f, ensure_ascii=False, indent=2)
        f.write("\n")
    with open(os.path.join(OUT, "sources.json"), "w", encoding="utf-8") as f:
        json.dump(sources_doc, f, ensure_ascii=False, indent=2)
        f.write("\n")
    # re-parse to be sure
    load(os.path.join(OUT, "questions.json"))
    load(os.path.join(OUT, "sources.json"))

with open(os.path.join(HERE, "kb_unmapped.txt"), "w", encoding="utf-8") as f:
    f.write("# ext questions not referenced by kb_spec.json\n")
    for key, mid, sc in attached:
        f.write(f"ATTACHED {key} -> {mid} (sim {sc})\n")
    for key, q, sc in unmapped:
        f.write(f"UNMAPPED {key} [{q.get('type')}] {q['question']} (best sim {sc})\n")
    for d in drops:
        f.write(f"DROPPED {d['ref']}: {d['why']}\n")
with open(os.path.join(HERE, "kb_followups.txt"), "w", encoding="utf-8") as f:
    for key, q in followups:
        f.write(f"{key}\t{q['question']}\t{q.get('originalWording') or ''}\t{','.join(q.get('sourceIds') or [])}\t{q.get('intent') or ''}\n")

# ---------------------------------------------------------------- report
print(f"ext files: {sorted(ext)}; videos: {len(videos)}; S sources: {len(s_sources)}")
for sid, a, b in dup_ids:
    print(f"note: duplicate source id {sid} in ext_{a} and ext_{b}; kept first (ext_{a})")
print(f"questions: {len(questions)}")
for t in TYPES:
    print(f"  {t:28s} {counts[t]}")
print("evidenceLevel:", dict(collections.Counter(q["evidenceLevel"] for q in questions)))
print("reliability:", dict(collections.Counter(q["reliability"] for q in questions)))
print("pressure:", dict(sorted(collections.Counter(q["pressure"] for q in questions).items())))
print("rewrittenFromDiscriminatory:", [q["id"] for q in questions if q.get("rewrittenFromDiscriminatory")])
print("with companies:", sum(1 for q in questions if q["companies"]))
print(f"ext questions: {len(ext_q)}, used {len(used_xq)}, FOLLOW_UP probes {len(followups)}, "
      f"dropped {len([d for d in drops if not d['ref'].startswith('YT-')])}, auto-attached {len(attached)}, unmapped {len(unmapped)}")
print(f"sources.json: {len(sources_doc['sources'])} sources ({len(video_sources)} videos), "
      f"{len(not_analyzed)} notAnalyzed, {len(coverage)} coverage; video reliability "
      f"{dict(collections.Counter(s['reliability'] for s in video_sources))}")
print(f"cited by main-session files: {len(cited)} ids, all present: "
      f"{all(c in known for c in cited)}")
for w in warnings:
    print("WARN:", w)
for e in errors:
    print("ERROR:", e)
print("OK" if not errors else f"FAILED with {len(errors)} errors (nothing written)")
sys.exit(1 if errors else 0)
