"""
면접 영상 자료 수집기 (추출 단계 전용 — 분석은 analyze 단계에서 따로 한다)
=====================================================================

46개 면접 관련 유튜브 영상에서 "실제로 확보할 수 있는 텍스트"를 최대한 모으고,
영상마다 어떤 방법을 시도했고 왜 실패했는지를 진단 파일로 남긴다.

수집 경로 (앞에서 성공하면 뒤는 시도하지 않는다)
    1. subtitles : yt-dlp 로 업로더 자막 → 자동 생성 자막 (한국어 우선, 없으면 영어)
                   여러 플레이어 클라이언트를 순서대로 시도한다.
    2. stt       : 음성만 받아 로컬 Whisper(faster-whisper)로 받아쓰기  (--stt 옵션)
    3. gemini    : Gemini API 의 공식 YouTube URL 영상 이해 기능으로 발화 내용을 받아 적기
                   (구글 서버가 영상을 직접 읽으므로 우리 IP 가 막혀도 동작)  (--gemini 옵션)
    4. metadata  : 위가 모두 실패하면 제목·채널·설명·챕터만 저장 (부분 분석용)

캐시와 재시도
    - extraction/<영상ID>/transcript.txt 가 이미 있으면 다시 받지 않는다.
    - --only-failed : 지난 실행에서 실패한 영상만 다시 시도한다.
    - 요청 사이에 간격(기본 20~35초 무작위)을 두고, 동시에 처리하는 영상 수를 제한한다(기본 1).
      유튜브는 짧은 시간에 요청이 몰리면 IP 단위로 봇 확인을 건다.

보안
    - 브라우저 쿠키는 --cookies-from-browser 로 "실행하는 그 순간에만" yt-dlp 가 읽는다.
      쿠키 파일을 만들거나 저장하지 않으며, 로그에도 남기지 않는다. (내 PC 에서만 쓸 것)
    - GEMINI_API_KEY 는 환경변수로만 읽고 파일·로그에 쓰지 않는다.
    - CAPTCHA 우회나 접근 제한 무력화는 하지 않는다. 봇 확인이 뜨면 그 영상은 실패로 기록하고 넘어간다.

실행 예
    pip install -U yt-dlp
    python tools/video-analysis/collect.py                       # 자막만
    python tools/video-analysis/collect.py --only-failed         # 실패한 것만 재시도
    python tools/video-analysis/collect.py --cookies-from-browser chrome   # 내 PC, 로그인한 크롬 세션 사용
    pip install -U faster-whisper && python tools/video-analysis/collect.py --stt
    GEMINI_API_KEY=... python tools/video-analysis/collect.py --gemini
"""

import argparse
import concurrent.futures
import csv
import json
import os
import random
import re
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

SCRIPT_DIRECTORY = Path(__file__).resolve().parent
VIDEO_LIST_FILE = SCRIPT_DIRECTORY / "videos.tsv"
EXTRACTION_DIRECTORY = SCRIPT_DIRECTORY / "extraction"
SUMMARY_REPORT_FILE = EXTRACTION_DIRECTORY / "_summary.tsv"

# yt-dlp 가 공식 지원하는 플레이어 클라이언트들. 클라이언트마다 봇 확인이 걸리는 정도가 달라 순서대로 시도한다.
YOUTUBE_PLAYER_CLIENTS = ["default", "android_vr", "web_embedded", "mweb"]
PREFERRED_SUBTITLE_LANGUAGES = ["ko", "ko-orig", "ko-KR", "en", "en-orig"]
# 앞에서부터 시도하고, 모델이 붐비거나(503) 없어졌으면(404) 다음 모델로 넘어간다
GEMINI_MODEL_NAMES = [name.strip() for name in os.environ.get("GEMINI_MODELS", "gemini-3.5-flash-lite,gemini-3.8-flash").split(",") if name.strip()]

# 실패 원인 분류: yt-dlp 오류 문장 → 원인 코드. 위에서부터 먼저 맞는 것을 쓴다.
FAILURE_CAUSE_PATTERNS = [
    # 유튜브가 이 IP 를 봇으로 판단: "봇이 아님을 확인" 문구, google.com/sorry(CAPTCHA) 리다이렉트, 플레이어 API 403
    ("BOT_CHECK_IP_BLOCK", r"not a bot|confirm you.?re not a bot|sorry/index|google\.com/sorry|unable to download api page: http error 403"),
    ("AGE_RESTRICTED", r"age.?restrict|confirm your age|inappropriate for some users"),
    ("GEO_BLOCKED", r"not available in your country|geo.?restrict|blocked it in your country"),
    ("AUTH_REQUIRED", r"members.?only|private video|sign in to view|login required|requires authentication"),
    ("DRM_PROTECTED", r"drm protected"),
    ("VIDEO_UNAVAILABLE", r"video unavailable|has been removed|does not exist"),
    ("NETWORK_BLOCKED", r"tunnel connection failed|403 forbidden \(agent proxy|timed out"),
    ("EXTRACTOR_ERROR", r"failed to extract|unable to extract|please report this issue"),
]

# 여러 스레드가 동시에 요청 간격을 지키도록 마지막 요청 시각을 공유한다.
request_pacing_lock = threading.Lock()
last_request_started_at = [0.0]


def classify_failure_cause(error_text):
    """yt-dlp/HTTP 오류 문장을 읽어 실패 원인 코드로 바꾼다. 모르는 오류는 UNKNOWN."""
    lowered_error_text = (error_text or "").lower()
    for cause_code, pattern in FAILURE_CAUSE_PATTERNS:
        if re.search(pattern, lowered_error_text):
            return cause_code
    return "UNKNOWN" if lowered_error_text.strip() else "NO_ERROR_TEXT"


def wait_for_request_slot(minimum_interval_seconds, maximum_interval_seconds):
    """직전 요청 이후 정해진 간격(무작위)이 지날 때까지 기다린다. 요청 폭주로 IP 가 막히는 걸 막는다."""
    with request_pacing_lock:
        required_gap_seconds = random.uniform(minimum_interval_seconds, maximum_interval_seconds)
        seconds_since_last_request = time.time() - last_request_started_at[0]
        if seconds_since_last_request < required_gap_seconds:
            time.sleep(required_gap_seconds - seconds_since_last_request)
        last_request_started_at[0] = time.time()


def read_video_list():
    """videos.tsv (영상ID<TAB>제목 | 채널) → [{'video_id', 'title', 'channel'}]"""
    video_entries = []
    with VIDEO_LIST_FILE.open(encoding="utf-8") as video_list_file:
        for row in csv.reader(video_list_file, delimiter="\t"):
            if len(row) < 2 or not row[0].strip():
                continue
            title_and_channel = row[1].rsplit(" | ", 1)
            video_entries.append({
                "video_id": row[0].strip(),
                "title": title_and_channel[0].strip(),
                "channel": title_and_channel[1].strip() if len(title_and_channel) > 1 else "",
            })
    return video_entries


def convert_vtt_to_plain_text(vtt_text):
    """vtt 의 시간표시·태그를 지우고, 자동 자막 특유의 반복 줄을 하나로 합쳐 문장만 남긴다."""
    plain_lines = []
    for raw_line in vtt_text.splitlines():
        if "-->" in raw_line or raw_line.startswith(("WEBVTT", "Kind:", "Language:", "NOTE")):
            continue
        cleaned_line = re.sub(r"<[^>]+>", "", raw_line).strip()
        if cleaned_line and (not plain_lines or plain_lines[-1] != cleaned_line):
            plain_lines.append(cleaned_line)
    return "\n".join(plain_lines)


def run_yt_dlp(arguments, timeout_seconds=180):
    """yt-dlp 를 실행하고 (성공 여부, 합쳐진 출력) 을 돌려준다."""
    try:
        completed_process = subprocess.run(
            [sys.executable, "-m", "yt_dlp", *arguments],  # 경고(WARNING)도 받아야 실패 원인을 정확히 분류할 수 있다
            capture_output=True, text=True, timeout=timeout_seconds,
        )
        return completed_process.returncode == 0, (completed_process.stdout or "") + (completed_process.stderr or "")
    except subprocess.TimeoutExpired:
        return False, "timed out"


def try_subtitles(video_entry, video_directory, command_options, attempt_log):
    """1단계: 자막 받기. 클라이언트별로 시도하고 성공하면 (본문, 출처 설명) 을 돌려준다."""
    video_url = f"https://www.youtube.com/watch?v={video_entry['video_id']}"
    cookie_arguments = ["--cookies-from-browser", command_options.cookies_from_browser] if command_options.cookies_from_browser else []

    for player_client in YOUTUBE_PLAYER_CLIENTS:
        for retry_number in range(command_options.retries + 1):
            wait_for_request_slot(command_options.min_interval, command_options.max_interval)
            client_arguments = [] if player_client == "default" else ["--extractor-args", f"youtube:player_client={player_client}"]
            succeeded, yt_dlp_output = run_yt_dlp([
                "--skip-download", "--ignore-no-formats-error",
                "--write-subs", "--write-auto-subs",
                "--sub-langs", ",".join(PREFERRED_SUBTITLE_LANGUAGES), "--sub-format", "vtt",
                "--write-info-json",
                *client_arguments, *cookie_arguments,
                "-o", str(video_directory / "raw" / "%(id)s.%(ext)s"),
                video_url,
            ])
            failure_cause = None if succeeded else classify_failure_cause(yt_dlp_output)
            attempt_log.append({
                "method": f"subtitles:{player_client}", "retry": retry_number,
                "result": "ok" if succeeded else "fail", "cause": failure_cause,
                "error": None if succeeded else last_error_line(yt_dlp_output),
            })

            downloaded_subtitles = pick_best_subtitle_file(video_directory / "raw")
            if downloaded_subtitles:
                language_code = downloaded_subtitles.name.split(".")[-2]
                subtitle_kind = "auto" if language_code.endswith("orig") or is_auto_caption(video_directory, language_code) else "uploader"
                return convert_vtt_to_plain_text(downloaded_subtitles.read_text(encoding="utf-8", errors="ignore")), f"subtitles:{player_client}:{language_code}:{subtitle_kind}"
            if succeeded:
                # 요청은 성공했는데 자막 파일이 없다 = 이 영상엔 해당 언어 자막이 없다. 다른 클라이언트도 결과는 같다.
                attempt_log[-1]["cause"] = "NO_SUBTITLES"
                return None, None
            if failure_cause in ("BOT_CHECK_IP_BLOCK", "NETWORK_BLOCKED"):
                time.sleep(command_options.backoff_seconds * (retry_number + 1))  # 지수적이진 않지만 점점 길게 쉰다
            else:
                break  # 같은 클라이언트로 재시도해도 결과가 같은 오류(연령·지역 제한 등)는 다음 클라이언트로
    return None, None


def pick_best_subtitle_file(raw_directory):
    """받은 vtt 중 선호 언어 순서대로 가장 앞선 것을 고른다."""
    if not raw_directory.exists():
        return None
    subtitle_files = list(raw_directory.glob("*.vtt"))
    for language_code in PREFERRED_SUBTITLE_LANGUAGES:
        for subtitle_file in subtitle_files:
            if subtitle_file.name.endswith(f".{language_code}.vtt"):
                return subtitle_file
    return subtitle_files[0] if subtitle_files else None


def is_auto_caption(video_directory, language_code):
    """info.json 을 보고 해당 언어 자막이 자동 생성 자막인지 판단한다."""
    for info_file in (video_directory / "raw").glob("*.info.json"):
        video_information = json.loads(info_file.read_text(encoding="utf-8"))
        return language_code not in (video_information.get("subtitles") or {})
    return True


def try_local_stt(video_entry, video_directory, command_options, attempt_log):
    """2단계: 음성만 받아 faster-whisper 로 받아쓰기. 실패하면 (None, None)."""
    try:
        from faster_whisper import WhisperModel
    except ImportError:
        attempt_log.append({"method": "stt", "result": "skip", "cause": "FASTER_WHISPER_NOT_INSTALLED"})
        return None, None

    wait_for_request_slot(command_options.min_interval, command_options.max_interval)
    cookie_arguments = ["--cookies-from-browser", command_options.cookies_from_browser] if command_options.cookies_from_browser else []
    succeeded, yt_dlp_output = run_yt_dlp([
        "-f", "bestaudio/best", "-x", "--audio-format", "m4a", *cookie_arguments,
        "--extractor-args", "youtube:player_client=android_vr",
        "-o", str(video_directory / "raw" / "audio.%(ext)s"),
        f"https://www.youtube.com/watch?v={video_entry['video_id']}",
    ], timeout_seconds=900)
    audio_files = [path for path in (video_directory / "raw").glob("audio.*")]
    if not audio_files:
        attempt_log.append({"method": "stt:audio-download", "result": "fail",
                            "cause": classify_failure_cause(yt_dlp_output), "error": last_error_line(yt_dlp_output)})
        return None, None

    speech_model = WhisperModel(command_options.whisper_model, device="auto", compute_type="int8")
    recognized_segments, _ = speech_model.transcribe(str(audio_files[0]), language="ko", vad_filter=True)
    transcript_text = "\n".join(segment.text.strip() for segment in recognized_segments)
    audio_files[0].unlink(missing_ok=True)  # 원본 음성은 저장하지 않는다(용량·저작권)
    attempt_log.append({"method": "stt", "result": "ok" if transcript_text else "fail", "cause": None if transcript_text else "EMPTY_TRANSCRIPT"})
    return (transcript_text, f"stt:faster-whisper-{command_options.whisper_model}") if transcript_text else (None, None)


def try_gemini_video_understanding(video_entry, command_options, attempt_log):
    """3단계: Gemini API 에 YouTube URL 을 그대로 주고 발화 내용을 받아 적게 한다(구글 서버가 영상을 읽는다).

    영상을 실제로 못 보고 지어내는 경우를 막기 위해, 첫 줄에 "화면/음성에서 확인한 영상 제목"을 적게 하고
    우리가 아는 제목과 대조한 결과(title_check)를 진단에 남긴다. 대조 실패한 받아쓰기는 분석에 쓰지 않는다.
    """
    gemini_api_key = os.environ.get("GEMINI_API_KEY", "")
    transcription_instruction = (
        "첫 줄에는 'VIDEO_TITLE: ' 뒤에 이 영상의 제목을 적으세요. 영상에 접근할 수 없으면 첫 줄에 'VIDEO_TITLE: UNAVAILABLE' 만 적고 끝내세요.\n"
        "둘째 줄부터는 화자가 실제로 말한 내용을 한국어로 빠짐없이 받아 적어 주세요. "
        "요약하지 말고 말한 순서대로 적되, 군더더기 추임새는 빼도 됩니다. 대략 1~2분마다 [mm:ss] 시간 표시를 넣어 주세요. "
        "화면에만 나오는 중요한 글자(슬라이드 제목, 질문 목록 등)가 있으면 [화면: ...] 으로 적어 주세요. "
        "들리지 않거나 확인할 수 없는 부분은 지어내지 말고 [불명확] 으로 표시하세요."
    )
    request_body = json.dumps({
        "contents": [{"parts": [
            {"file_data": {"file_uri": f"https://www.youtube.com/watch?v={video_entry['video_id']}"}},
            {"text": transcription_instruction},
        ]}],
        "generationConfig": {"temperature": 0.0, "maxOutputTokens": 65536},
    }).encode("utf-8")
    request_headers = {"Content-Type": "application/json"}
    if gemini_api_key:
        # 키가 환경변수에 있으면 헤더로 보낸다. (클라우드 환경의 Network secret 으로 프록시가 넣어 주는 경우엔 비어 있어도 된다)
        request_headers["x-goog-api-key"] = gemini_api_key

    for gemini_model_name in GEMINI_MODEL_NAMES:
        method_name = f"gemini:{gemini_model_name}"
        gemini_endpoint = f"https://generativelanguage.googleapis.com/v1beta/models/{gemini_model_name}:generateContent"
        for retry_number in range(command_options.retries + 1):
            try:
                with urllib.request.urlopen(urllib.request.Request(gemini_endpoint, data=request_body, headers=request_headers), timeout=900) as http_response:
                    response_json = json.loads(http_response.read().decode("utf-8"))
                first_candidate = (response_json.get("candidates") or [{}])[0]
                candidate_parts = first_candidate.get("content", {}).get("parts", [])
                response_text = "\n".join(part.get("text", "") for part in candidate_parts).strip()
                seen_title, _, transcript_text = response_text.partition("\n")
                seen_title = seen_title.replace("VIDEO_TITLE:", "").strip()
                title_check = judge_title_match(video_entry["title"], seen_title)
                attempt_record = {"method": method_name, "retry": retry_number, "seen_title": seen_title[:200],
                                  "title_check": title_check, "finish_reason": first_candidate.get("finishReason"),
                                  "usage": response_json.get("usageMetadata")}
                if seen_title.upper() == "UNAVAILABLE" or not transcript_text.strip():
                    attempt_log.append({**attempt_record, "result": "fail", "cause": "GEMINI_CANNOT_ACCESS_VIDEO"})
                    return None, None
                # Gemini 는 YouTube 메타데이터의 제목이 아니라 "내용을 보고 지은 제목"을 적는 경우가 많아 글자 대조만으로는
                # 다른 영상인지 단정할 수 없다. 그래서 버리지 않고 저장하되, 불일치는 '검증 필요'로 표시해 분석 단계에서
                # 사람이(또는 분석자가) 내용과 제목의 주제가 맞는지 확인하게 한다. 확인 전에는 분석 근거로 쓰지 않는다.
                attempt_log.append({**attempt_record, "result": "ok" if title_check != "mismatch" else "needs_review",
                                    "cause": None if title_check != "mismatch" else "TITLE_CHECK_MISMATCH_NEEDS_REVIEW"})
                verification_label = "검증 필요: 제목 대조 불일치" if title_check == "mismatch" else f"title_check={title_check}"
                return transcript_text.strip(), f"{method_name} ({verification_label}, gemini_seen_title={seen_title[:80]})"
            except urllib.error.HTTPError as http_error:
                error_body = http_error.read().decode("utf-8", errors="ignore")[:300]
                cause_code = {400: "GEMINI_BAD_REQUEST", 401: "GEMINI_NO_KEY", 403: "GEMINI_FORBIDDEN", 404: "GEMINI_MODEL_GONE",
                              429: "GEMINI_RATE_LIMIT", 503: "GEMINI_OVERLOADED"}.get(http_error.code, f"GEMINI_HTTP_{http_error.code}")
                attempt_log.append({"method": method_name, "retry": retry_number, "result": "fail", "cause": cause_code, "error": error_body})
                if http_error.code == 404:
                    break                      # 다음 모델로
                if http_error.code not in (429, 500, 503):
                    return None, None          # 키·요청 문제는 다른 모델로 가도 같다
                time.sleep(command_options.backoff_seconds * (retry_number + 1))
            except (urllib.error.URLError, TimeoutError) as network_error:
                attempt_log.append({"method": method_name, "retry": retry_number, "result": "fail",
                                    "cause": classify_failure_cause(str(network_error)), "error": str(network_error)[:300]})
    return None, None


def judge_title_match(known_title, seen_title):
    """알고 있는 제목과 Gemini 가 본 제목을 글자 단위로 비교: match / partial / mismatch"""
    def normalize(text):
        return set(re.sub(r"[^0-9a-z가-힣]", "", text.lower()))
    known_characters, seen_characters = normalize(known_title), normalize(seen_title)
    if not known_characters or not seen_characters:
        return "mismatch"
    overlap_ratio = len(known_characters & seen_characters) / len(known_characters)
    return "match" if overlap_ratio >= 0.6 else "partial" if overlap_ratio >= 0.35 else "mismatch"


def save_metadata(video_entry, video_directory):
    """4단계(항상 실행): info.json 이 있으면 설명·챕터를, 없으면 oEmbed 로 제목·채널만 저장한다."""
    metadata = {"video_id": video_entry["video_id"], "title": video_entry["title"], "channel": video_entry["channel"],
                "url": f"https://www.youtube.com/watch?v={video_entry['video_id']}"}
    for info_file in (video_directory / "raw").glob("*.info.json"):
        video_information = json.loads(info_file.read_text(encoding="utf-8"))
        metadata.update({
            "description": video_information.get("description"),
            "chapters": [{"start": chapter.get("start_time"), "title": chapter.get("title")} for chapter in (video_information.get("chapters") or [])],
            "duration_seconds": video_information.get("duration"),
            "upload_date": video_information.get("upload_date"),
            "uploader_subtitle_languages": sorted((video_information.get("subtitles") or {}).keys()),
            "auto_caption_has_korean": "ko" in (video_information.get("automatic_captions") or {}),
            "age_limit": video_information.get("age_limit"),
            "availability": video_information.get("availability"),
        })
    (video_directory / "metadata.json").write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding="utf-8")
    return metadata


def last_error_line(tool_output):
    """출력에서 마지막 ERROR 줄만 뽑아 진단에 남긴다 (쿠키·키 같은 민감값은 yt-dlp 가 출력하지 않는다)."""
    error_lines = [line for line in tool_output.splitlines() if "ERROR" in line or "error" in line.lower()]
    return (error_lines[-1] if error_lines else tool_output.strip().splitlines()[-1] if tool_output.strip() else "")[:400]


def collect_one_video(video_entry, command_options):
    """영상 하나를 처리하고 진단 정보를 돌려준다."""
    video_directory = EXTRACTION_DIRECTORY / video_entry["video_id"]
    (video_directory / "raw").mkdir(parents=True, exist_ok=True)
    transcript_file = video_directory / "transcript.txt"
    diagnosis_file = video_directory / "diagnosis.json"

    if transcript_file.exists() and not command_options.force:
        return json.loads(diagnosis_file.read_text(encoding="utf-8")) if diagnosis_file.exists() else {"video_id": video_entry["video_id"], "final_data": "cached"}

    attempt_log = []
    transcript_text, transcript_source = (None, None)
    if not command_options.skip_subtitles:
        transcript_text, transcript_source = try_subtitles(video_entry, video_directory, command_options, attempt_log)
    if not transcript_text and command_options.stt:
        transcript_text, transcript_source = try_local_stt(video_entry, video_directory, command_options, attempt_log)
    if not transcript_text and command_options.gemini:
        transcript_text, transcript_source = try_gemini_video_understanding(video_entry, command_options, attempt_log)
    metadata = save_metadata(video_entry, video_directory)

    if transcript_text:
        transcript_file.write_text(
            f"# {video_entry['title']} | {video_entry['channel']}\n# {metadata['url']}\n# source: {transcript_source}\n\n{transcript_text}\n",
            encoding="utf-8")

    failure_causes = [attempt["cause"] for attempt in attempt_log if attempt.get("cause")]
    diagnosis = {
        "video_id": video_entry["video_id"],
        "url": metadata["url"],
        "title": video_entry["title"],
        "collected_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "uploader_subtitles": metadata.get("uploader_subtitle_languages", "unknown(메타데이터 미확보)"),
        "auto_caption_korean": metadata.get("auto_caption_has_korean", "unknown(메타데이터 미확보)"),
        "auth_used": f"browser-cookies:{command_options.cookies_from_browser}" if command_options.cookies_from_browser else "none",
        "attempts": attempt_log,
        "main_failure_cause": None if transcript_text else (max(set(failure_causes), key=failure_causes.count) if failure_causes else "UNKNOWN"),
        "final_data": transcript_source or ("metadata+description" if metadata.get("description") else "title+channel only"),
    }
    diagnosis_file.write_text(json.dumps(diagnosis, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[{video_entry['video_id']}] {diagnosis['final_data']}" + ("" if transcript_text else f"  (원인: {diagnosis['main_failure_cause']})"), flush=True)
    return diagnosis


def main():
    argument_parser = argparse.ArgumentParser(description="면접 영상 자료 수집기")
    argument_parser.add_argument("--only-failed", action="store_true", help="지난 실행에서 transcript 를 못 얻은 영상만 처리")
    argument_parser.add_argument("--force", action="store_true", help="캐시를 무시하고 다시 받기")
    argument_parser.add_argument("--ids", nargs="*", help="특정 영상 ID 만 처리")
    argument_parser.add_argument("--workers", type=int, default=1, help="동시에 처리할 영상 수 (기본 1, 많을수록 차단 위험)")
    argument_parser.add_argument("--min-interval", type=float, default=20.0, help="요청 사이 최소 간격(초)")
    argument_parser.add_argument("--max-interval", type=float, default=35.0, help="요청 사이 최대 간격(초)")
    argument_parser.add_argument("--retries", type=int, default=1, help="같은 방법 재시도 횟수")
    argument_parser.add_argument("--backoff-seconds", type=float, default=60.0, help="봇 확인·429 뒤 쉬는 기본 시간")
    argument_parser.add_argument("--cookies-from-browser", default=None, help="내 PC 에서만: chrome / edge / firefox 등. 쿠키는 저장하지 않는다")
    argument_parser.add_argument("--stt", action="store_true", help="자막이 없으면 음성 → faster-whisper 받아쓰기")
    argument_parser.add_argument("--whisper-model", default="small", help="faster-whisper 모델 크기 (tiny/base/small/medium)")
    argument_parser.add_argument("--skip-subtitles", action="store_true", help="YouTube 직접 접근(자막·STT)을 건너뜀 — IP 가 차단된 서버에서 Gemini 만 쓸 때")
    argument_parser.add_argument("--gemini", action="store_true", help="자막·STT 실패 시 Gemini 공식 YouTube 영상 이해로 받아 적기")
    command_options = argument_parser.parse_args()

    EXTRACTION_DIRECTORY.mkdir(exist_ok=True)
    video_entries = read_video_list()
    if command_options.ids:
        video_entries = [entry for entry in video_entries if entry["video_id"] in set(command_options.ids)]
    if command_options.only_failed:
        video_entries = [entry for entry in video_entries if not (EXTRACTION_DIRECTORY / entry["video_id"] / "transcript.txt").exists()]

    print(f"처리 대상 {len(video_entries)}개 (동시 {command_options.workers}개, 간격 {command_options.min_interval}~{command_options.max_interval}초)")
    with concurrent.futures.ThreadPoolExecutor(max_workers=command_options.workers) as executor:
        list(executor.map(lambda entry: collect_one_video(entry, command_options), video_entries))

    # 전체 요약표: 모든 영상(이번에 처리하지 않은 것 포함)의 최신 진단을 모은다.
    summary_rows = [["video_id", "final_data", "main_failure_cause", "uploader_subtitles", "auto_caption_korean", "title"]]
    for entry in read_video_list():
        diagnosis_file = EXTRACTION_DIRECTORY / entry["video_id"] / "diagnosis.json"
        diagnosis = json.loads(diagnosis_file.read_text(encoding="utf-8")) if diagnosis_file.exists() else {}
        summary_rows.append([entry["video_id"], diagnosis.get("final_data", "not attempted"), diagnosis.get("main_failure_cause") or "",
                             diagnosis.get("uploader_subtitles", ""), diagnosis.get("auto_caption_korean", ""), entry["title"]])
    with SUMMARY_REPORT_FILE.open("w", encoding="utf-8", newline="") as summary_file:
        csv.writer(summary_file, delimiter="\t").writerows(summary_rows)
    transcript_count = sum(1 for entry in read_video_list() if (EXTRACTION_DIRECTORY / entry["video_id"] / "transcript.txt").exists())
    print(f"\n텍스트 확보 {transcript_count}/{len(summary_rows) - 1}개. 요약표: {SUMMARY_REPORT_FILE}")


if __name__ == "__main__":
    main()
