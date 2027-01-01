#!/usr/bin/env python3
"""Rahabi Downloader — iOS Backend Script for Apple Shortcuts + a-Shell mini.

Pure Python 3 standard-library wrapper around yt-dlp and FFmpeg designed to run
locally inside a-Shell mini on iOS/iPadOS via Apple Shortcuts "Execute Command".

Usage examples:
    python3 rahabi_ios.py --mode video_1080 --url "https://youtu.be/..." --json
    python3 rahabi_ios.py --mode video_1080 --url "https://youtu.be/..." --callback "Rahabi Downloader"
    python3 rahabi_ios.py --mode audio_mp3 --url "https://..." --json
    python3 rahabi_ios.py --mode update --json
    python3 rahabi_ios.py --mode setup --json
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request
import webbrowser
from pathlib import Path
from typing import Any, Dict, List, Optional, Sequence, Tuple

SCRIPT_VERSION = "1.3.2"
RAW_SCRIPT_URL = (
    "https://raw.githubusercontent.com/moaath-rahabi/Rahabi-YT-Downloader/main/ios/rahabi_ios.py"
)
OUT_DIR_NAME = "rahabi_out"
DEFAULT_COOKIES_NAME = "rahabi_cookies.txt"

YOUTUBE_CLIENT_STRATEGIES: Tuple[Tuple[str, Optional[str]], ...] = (
    ("tv_embedded", "youtube:player_client=tv_embedded"),
    ("mediaconnect", "youtube:player_client=mediaconnect"),
    ("default", None),
    ("android_vr", "youtube:player_client=android_vr"),
)

VALID_MODES = (
    "video_1080",
    "video_720",
    "video_best",
    "audio_mp3",
    "audio_m4a",
    "update",
    "setup",
)

AUDIO_MODES = ("audio_mp3", "audio_m4a")
VIDEO_MODES = ("video_1080", "video_720", "video_best")

_URL_REGEX = re.compile(r"https?://[^\s<>\"'\]\)]+", re.IGNORECASE)
_TRAILING_PUNCT = ".,;:!?)>]}'\"،؛؟"

_PLATFORM_RULES: Tuple[Tuple[Tuple[str, ...], str], ...] = (
    (("youtube.com", "youtu.be", "music.youtube.com"), "YouTube"),
    (("instagram.com", "instagr.am"), "Instagram"),
    (("tiktok.com", "vm.tiktok.com", "vt.tiktok.com"), "TikTok"),
    (("facebook.com", "fb.watch", "fb.com"), "Facebook"),
    (("x.com", "twitter.com", "t.co", "fxtwitter.com", "vxtwitter.com", "fixupx.com", "fixvx.com"), "X / Twitter"),
    (("threads.com", "threads.net"), "Threads"),
    (("reddit.com", "redd.it"), "Reddit"),
    (("vimeo.com",), "Vimeo"),
    (("soundcloud.com",), "SoundCloud"),
)


def _log(msg: str, quiet: bool = False) -> None:
    if not quiet:
        print(msg, file=sys.stderr, flush=True)


def normalize_mode(raw_mode: Optional[str]) -> str:
    """Normalize Arabic/English quick-list labels or canonical mode names."""
    cleaned = (raw_mode or "").strip().lower()
    if not cleaned:
        return "video_1080"
    if cleaned in VALID_MODES:
        return cleaned
    alias_rules: Tuple[Tuple[Tuple[str, ...], str], ...] = (
        (("تحديث", "update"), "update"),
        (("إعداد", "اعداد", "setup"), "setup"),
        (("m4a",), "audio_m4a"),
        (("mp3", "صوت", "audio"), "audio_mp3"),
        (("720",), "video_720"),
        (("4k", "أعلى", "اعلى", "best"), "video_best"),
        (("1080", "فيديو", "video"), "video_1080"),
    )
    for keywords, mode in alias_rules:
        if any(k in cleaned for k in keywords):
            return mode
    raise ValueError(f"Unsupported mode: {raw_mode}")


def read_clipboard() -> Optional[str]:
    """Read text from the iOS clipboard via pbpaste when available."""
    pbpaste = shutil.which("pbpaste")
    if not pbpaste:
        return None
    try:
        res = subprocess.run(
            [pbpaste],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            timeout=5,
            check=False,
        )
        if res.returncode == 0:
            text = (res.stdout or "").strip()
            return text or None
    except Exception:
        pass
    return None


def extract_url(raw_text: Optional[str]) -> Optional[str]:
    """Extract the first valid http/https URL from raw Share Sheet input."""
    if not raw_text:
        return None
    match = _URL_REGEX.search(raw_text)
    if not match:
        return None
    candidate = match.group(0).rstrip(_TRAILING_PUNCT)
    parsed = urllib.parse.urlparse(candidate)
    if parsed.scheme not in ("http", "https") or not parsed.netloc:
        return None
    return candidate


def detect_platform(url: str) -> str:
    """Identify the platform name from a media URL."""
    try:
        host = urllib.parse.urlparse(url).netloc.lower()
    except Exception:
        return "Web"
    if host.startswith("www."):
        host = host[4:]
    if host.startswith("m."):
        host = host[2:]
    for domains, label in _PLATFORM_RULES:
        for domain in domains:
            if host == domain or host.endswith("." + domain):
                return label
    return "Web"


def has_ffmpeg() -> bool:
    """Return True if ffmpeg executable is available on PATH."""
    return shutil.which("ffmpeg") is not None


def _get_yt_dlp_version() -> Optional[str]:
    """Return installed yt-dlp version string if available."""
    try:
        import yt_dlp  # type: ignore

        ver = getattr(yt_dlp, "version", None)
        if ver is not None and hasattr(ver, "__version__"):
            return str(ver.__version__)
        return str(getattr(yt_dlp, "__version__", "installed"))
    except Exception:
        pass

    cmd = _resolve_yt_dlp_cmd()
    if not cmd:
        return None
    try:
        res = subprocess.run(
            [*cmd, "--version"],
            capture_output=True,
            text=True,
            timeout=15,
            check=False,
        )
        if res.returncode == 0 and res.stdout.strip():
            return res.stdout.strip().splitlines()[0]
    except Exception:
        pass
    return None


def _resolve_yt_dlp_cmd() -> Optional[List[str]]:
    """Resolve the command prefix to invoke yt-dlp safely in a-Shell mini."""
    try:
        import yt_dlp  # type: ignore  # noqa: F401

        return [sys.executable, "-m", "yt_dlp"]
    except Exception:
        pass
    exe = shutil.which("yt-dlp")
    if exe:
        return [exe]
    return None


def _is_apple_darwin() -> bool:
    """Return True when running on Apple Darwin platforms (iOS/iPadOS/macOS)."""
    if sys.platform == "darwin":
        return True
    try:
        return hasattr(os, "uname") and os.uname().sysname == "Darwin"
    except Exception:
        return False


def _ensure_ios_ejs_helpers(force_upgrade: bool = False, quiet: bool = False) -> None:
    """Best-effort, non-fatal install/upgrade of pure-Python Apple WebKit JS helpers on Darwin."""
    if not _is_apple_darwin():
        return

    pkgs: List[str] = []
    if sys.version_info >= (3, 11):
        need_ejs = force_upgrade
        if not need_ejs:
            try:
                import yt_dlp_ejs  # type: ignore  # noqa: F401
            except Exception:
                need_ejs = True
        if need_ejs:
            pkgs.append("yt-dlp-ejs")

    if sys.version_info >= (3, 10):
        need_jsi = force_upgrade
        if not need_jsi:
            try:
                import yt_dlp_plugins.extractor.webkit_jsi  # type: ignore  # noqa: F401
            except Exception:
                need_jsi = True
        if need_jsi:
            pkgs.append("yt-dlp-apple-webkit-jsi")

    if not pkgs:
        return

    _log(f"[Rahabi] Ensuring iOS JS helpers ({', '.join(pkgs)})...", quiet=quiet)
    try:
        res = subprocess.run(
            [sys.executable, "-m", "pip", "install", "-U", "--no-cache-dir", *pkgs],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            timeout=120,
            check=False,
        )
        if res.returncode != 0:
            detail = (res.stderr or res.stdout or "").strip().splitlines()
            tail = detail[-1] if detail else f"exit code {res.returncode}"
            _log(f"[Rahabi] Optional iOS JS helper install skipped: {tail}", quiet=quiet)
    except Exception as exc:
        _log(f"[Rahabi] Optional iOS JS helper install skipped: {exc}", quiet=quiet)


def _install_or_upgrade_yt_dlp(quiet: bool = False) -> Tuple[bool, str]:
    """Install or upgrade yt-dlp using pip without polluting stdout."""
    _log("[Rahabi] Updating yt-dlp via pip...", quiet=quiet)
    cmd = [
        sys.executable,
        "-m",
        "pip",
        "install",
        "-U",
        "--no-cache-dir",
        "yt-dlp",
    ]
    try:
        res = subprocess.run(
            cmd,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            timeout=180,
            check=False,
        )
    except Exception as exc:
        return False, f"تعذر تثبيت yt-dlp / Failed to install yt-dlp: {exc}"

    if res.returncode != 0:
        detail = (res.stderr or res.stdout or "").strip().splitlines()
        tail = detail[-1] if detail else f"exit code {res.returncode}"
        return False, f"فشل تثبيت أو تحديث yt-dlp / pip failed: {tail}"

    version = _get_yt_dlp_version() or "latest"
    _ensure_ios_ejs_helpers(force_upgrade=True, quiet=quiet)
    return True, version


def ensure_yt_dlp(quiet: bool = False) -> Tuple[bool, str]:
    """Ensure yt-dlp is installed, installing it automatically if missing."""
    existing = _get_yt_dlp_version()
    if existing:
        _ensure_ios_ejs_helpers(force_upgrade=False, quiet=quiet)
        return True, existing
    return _install_or_upgrade_yt_dlp(quiet=quiet)


def cleanup_old_files(out_dir: Path, max_keep: int = 3) -> int:
    """Keep only the most recent `max_keep` top-level files in `out_dir`."""
    if not out_dir.exists() or not out_dir.is_dir():
        return 0
    files: List[Path] = [p for p in out_dir.iterdir() if p.is_file()]
    if len(files) <= max_keep:
        return 0
    files.sort(key=lambda p: p.stat().st_mtime, reverse=True)
    to_remove = files[max_keep:] if max_keep > 0 else files
    removed = 0
    for path in to_remove:
        try:
            path.unlink()
            removed += 1
        except OSError:
            pass
    return removed


def resolve_cookies_path(explicit_cookies: Optional[str]) -> Optional[Path]:
    """Return a valid non-empty cookies file path if explicitly provided or present in ~/Documents."""
    candidates: List[Path] = []
    if explicit_cookies:
        candidates.append(Path(explicit_cookies).expanduser())
    else:
        candidates.append(Path.home() / "Documents" / DEFAULT_COOKIES_NAME)
        candidates.append(Path.cwd() / DEFAULT_COOKIES_NAME)

    for path in candidates:
        try:
            if path.is_file() and path.stat().st_size > 0:
                return path
        except OSError:
            continue
    return None


def build_yt_dlp_args(
    mode: str,
    url: str,
    out_template: str,
    ffmpeg_available: bool,
    subtitles: bool = False,
    cookies_path: Optional[Path] = None,
    extractor_args: Optional[str] = None,
    out_dir: Optional[Path] = None,
) -> List[str]:
    """Build iOS-Photos-compatible yt-dlp CLI arguments (without executable prefix)."""
    args: List[str] = [
        "--no-playlist",
        "--no-mtime",
        "--no-warnings",
        "--restrict-filenames",
        "--print",
        "after_move:filepath",
    ]
    if out_dir is not None:
        args.extend(["-P", str(out_dir)])
    args.extend(["-o", out_template])

    if mode in ("video_1080", "video_720"):
        height = 1080 if mode == "video_1080" else 720
        args.extend(["-S", f"res:{height},vcodec:h264,acodec:aac,ext:mp4:m4a"])
        if ffmpeg_available:
            args.extend([
                "-f",
                f"bv*[height<={height}]+ba/b[height<={height}]/b",
                "--merge-output-format",
                "mp4",
                "--remux-video",
                "mp4",
                "--postprocessor-args",
                "Merger+ffmpeg:-movflags +faststart",
            ])
        else:
            args.extend([
                "-f",
                f"b[height<={height}][ext=mp4]/b[ext=mp4]/b",
            ])
    elif mode == "video_best":
        args.extend(["-S", "vcodec:h264,acodec:aac,ext:mp4:m4a"])
        if ffmpeg_available:
            args.extend([
                "-f",
                "bv*+ba/b",
                "--merge-output-format",
                "mp4",
                "--remux-video",
                "mp4",
                "--postprocessor-args",
                "Merger+ffmpeg:-movflags +faststart",
            ])
        else:
            args.extend(["-f", "b[ext=mp4]/b"])
    elif mode == "audio_mp3":
        args.extend([
            "-f",
            "bestaudio/best",
            "-x",
            "--audio-format",
            "mp3",
            "--audio-quality",
            "0",
            "--embed-metadata",
        ])
        if ffmpeg_available:
            args.append("--embed-thumbnail")
    elif mode == "audio_m4a":
        args.extend([
            "-f",
            "bestaudio[ext=m4a]/bestaudio/best",
            "-x",
            "--audio-format",
            "m4a",
            "--audio-quality",
            "0",
            "--embed-metadata",
        ])
    else:
        raise ValueError(f"Unsupported download mode: {mode}")

    if subtitles and mode in VIDEO_MODES:
        args.extend([
            "--write-subs",
            "--write-auto-subs",
            "--sub-langs",
            "ar,en",
            "--embed-subs",
        ])

    if cookies_path is not None:
        try:
            if cookies_path.is_file() and cookies_path.stat().st_size > 0:
                args.extend(["--cookies", str(cookies_path)])
        except OSError:
            pass

    if extractor_args:
        args.extend(["--extractor-args", extractor_args])

    args.append(url)
    return args


def _probe_video_codec(file_path: Path) -> Optional[str]:
    """Return video codec name using ffprobe if available."""
    ffprobe = shutil.which("ffprobe")
    if not ffprobe:
        return None
    try:
        res = subprocess.run(
            [
                ffprobe,
                "-v",
                "error",
                "-select_streams",
                "v:0",
                "-show_entries",
                "stream=codec_name",
                "-of",
                "default=noprint_wrappers=1:nokey=1",
                str(file_path),
            ],
            capture_output=True,
            text=True,
            timeout=15,
            check=False,
        )
        if res.returncode == 0 and res.stdout.strip():
            return res.stdout.strip().splitlines()[0].lower()
    except Exception:
        pass
    return None


def _ensure_ios_compatible_video(file_path: Path, quiet: bool = False) -> Path:
    """Transcode non-H.264/HEVC or non-MP4 videos to iOS-Photos-safe MP4 if ffmpeg exists."""
    if not has_ffmpeg():
        return file_path
    ext = file_path.suffix.lower()
    codec = _probe_video_codec(file_path)
    ios_safe_codecs = {"h264", "avc1", "hevc", "h265"}
    if ext == ".mp4" and (codec is None or codec in ios_safe_codecs):
        return file_path

    _log(f"[Rahabi] Converting {file_path.name} ({codec or ext}) for iOS Photos...", quiet=quiet)
    out_path = file_path.with_name(f"{file_path.stem}_ios.mp4")
    cmd = [
        "ffmpeg",
        "-y",
        "-i",
        str(file_path),
        "-c:v",
        "libx264",
        "-pix_fmt",
        "yuv420p",
        "-c:a",
        "aac",
        "-movflags",
        "+faststart",
        str(out_path),
    ]
    try:
        res = subprocess.run(
            cmd,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            timeout=300,
            check=False,
        )
        if res.returncode == 0 and out_path.is_file() and out_path.stat().st_size > 0:
            try:
                file_path.unlink()
            except OSError:
                pass
            return out_path
    except Exception as exc:
        _log(f"[Rahabi] Transcode skipped: {exc}", quiet=quiet)
    return file_path


def _relative_output_path(file_path: Path, base_dir: Path) -> str:
    """Return a clean POSIX path relative to cwd (e.g., 'rahabi_out/video.mp4') for a-Shell Get File."""
    try:
        return file_path.resolve().relative_to(base_dir.resolve()).as_posix()
    except ValueError:
        return f"{OUT_DIR_NAME}/{file_path.name}"


def _extract_error_tail(raw_err: str) -> str:
    """Extract the most informative error line from yt-dlp output (max 260 chars)."""
    lines = [ln.strip() for ln in raw_err.splitlines() if ln.strip()]
    if not lines:
        return "Unknown download error"
    err_lines = [ln for ln in lines if ln.upper().startswith("ERROR:")]
    chosen = err_lines[-1] if err_lines else lines[-1]
    return chosen[:260]


def _load_netscape_cookie_header(cookies_path: Optional[Path], domains: Tuple[str, ...]) -> str:
    """Read matching Netscape cookie entries into a Cookie HTTP header."""
    if cookies_path is None:
        return ""
    try:
        pairs: Dict[str, str] = {}
        for line in cookies_path.read_text(encoding="utf-8", errors="ignore").splitlines():
            s = line.strip()
            if not s or s.startswith("#"):
                continue
            cols = s.split("\t")
            if len(cols) >= 7:
                dom = cols[0].lower()
                if any(dom == d or dom.endswith(d) for d in domains):
                    pairs[cols[5].strip()] = cols[6].strip()
        return "; ".join(f"{k}={v}" for k, v in pairs.items() if k and v)
    except OSError:
        return ""


def _parse_threads_video_from_html(html: str, expected_shortcode: Optional[str]) -> Optional[str]:
    """Extract the highest-resolution direct video URL from Threads SSR JSON blocks."""
    exact: List[Tuple[int, str]] = []
    fallback: List[Tuple[int, str]] = []

    def walk(node: Any) -> None:
        if isinstance(node, dict):
            code = str(node.get("code") or "").strip()
            vv = node.get("video_versions")
            if isinstance(vv, list) and vv:
                best: Optional[Tuple[int, str]] = None
                for item in vv:
                    if isinstance(item, dict) and str(item.get("url", "")).startswith("http"):
                        area = int(item.get("width") or 0) * int(item.get("height") or 0)
                        if best is None or area > best[0]:
                            best = (area, str(item["url"]))
                if best is not None:
                    if expected_shortcode and code == expected_shortcode:
                        exact.append(best)
                    elif not expected_shortcode and code:
                        fallback.append(best)
            for v in node.values():
                walk(v)
        elif isinstance(node, list):
            for it in node:
                walk(it)

    for m in re.finditer(r'<script[^>]*type=["\']application/json["\'][^>]*>(.*?)</script>', html, re.S | re.I):
        body = m.group(1).strip()
        if not body.startswith("{") or "video_versions" not in body:
            continue
        if expected_shortcode and expected_shortcode not in body:
            continue
        try:
            walk(json.loads(body))
        except Exception:
            continue
        if exact:
            break

    candidates = exact or fallback
    if not candidates:
        return None
    candidates.sort(key=lambda pair: pair[0], reverse=True)
    return candidates[0][1]


def _resolve_threads_direct_url(url: str, cookies_path: Optional[Path] = None) -> Tuple[Optional[str], Optional[str]]:
    """Resolve a Threads share or post URL to a direct MP4 URL. Returns (video_url, error_message)."""
    class _NoRedirect(urllib.request.HTTPRedirectHandler):
        def redirect_request(self, req: Any, fp: Any, code: int, msg: str, headers: Any, newurl: str) -> None:
            return None

    target_url = url.strip()
    if re.search(r"threads\.(?:com|net)/share/[A-Za-z0-9_-]+", target_url, re.I):
        try:
            opener = urllib.request.build_opener(_NoRedirect)
            req = urllib.request.Request(target_url, headers={"User-Agent": "curl/8.4.0"})
            opener.open(req, timeout=10)
        except urllib.error.HTTPError as exc:
            loc = exc.headers.get("Location") if exc.headers else None
            if loc and loc.startswith("http"):
                target_url = loc

    canonical = target_url.split("?", 1)[0].split("#", 1)[0].rstrip("/")
    canonical = re.sub(r"^https?://(?:www\.)?threads\.net", "https://www.threads.com", canonical, flags=re.I)
    sc_match = re.search(r"threads\.(?:com|net)/(?:@[^/]+/)?(?:post|t)/([A-Za-z0-9_-]{5,})", canonical, re.I)
    shortcode = sc_match.group(1) if sc_match else None

    cookie_hdr = _load_netscape_cookie_header(cookies_path, (".threads.com", ".threads.net"))
    header_attempts: List[Dict[str, str]] = []
    base_hdrs = {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
        "Sec-Fetch-Mode": "navigate",
        "Sec-Fetch-Dest": "document",
        "Sec-Fetch-Site": "none",
    }
    if cookie_hdr:
        header_attempts.append({**base_hdrs, "Cookie": cookie_hdr})
    header_attempts.append(base_hdrs)

    last_html = ""
    for hdrs in header_attempts:
        try:
            with urllib.request.urlopen(urllib.request.Request(canonical, headers=hdrs), timeout=15) as resp:
                html = resp.read().decode("utf-8", errors="replace")
            last_html = html
            vid_url = _parse_threads_video_from_html(html, shortcode)
            if vid_url:
                return vid_url, None
        except Exception:
            continue

    low = last_html.lower()
    if any(k in low for k in ("this content isn't available to everyone", "restricted to certain audiences", "login_required", "noindex,noimageindex")):
        return None, (
            "هذا المنشور على Threads مقيّد لفئة معينة من الجمهور ويتطلب تسجيل دخول "
            f"(ضع ملف {DEFAULT_COOKIES_NAME} في ~/Documents). / Threads post requires login."
        )
    return None, "لم يتم العثور على فيديو متاح في رابط Threads هذا. / No downloadable video found in this Threads post."


def _extract_tweet_id_and_index(url: str) -> Tuple[Optional[str], Optional[int]]:
    """Extract tweet numeric ID and optional 1-based video index from an X / Twitter URL."""
    m = re.search(
        r"(?:x\.com|twitter\.com|fxtwitter\.com|vxtwitter\.com|fixupx\.com|fixvx\.com)/(?:[^/]+/)?status/(\d+)(?:/(?:video|photo)/(\d+))?",
        url,
        re.I,
    )
    if not m:
        return None, None
    idx = int(m.group(2)) if m.group(2) else None
    return m.group(1), idx


def _parse_fxtwitter_video_url(json_str: str, media_index: Optional[int] = None) -> Optional[str]:
    """Extract highest-bitrate MP4 URL from api.fxtwitter.com JSON response."""
    try:
        data = json.loads(json_str)
    except Exception:
        return None
    if data.get("code") != 200:
        return None
    videos = ((data.get("tweet") or {}).get("media") or {}).get("videos") or []
    if not videos:
        return None
    chosen_idx = max(0, min((media_index or 1) - 1, len(videos) - 1))
    vobj = videos[chosen_idx]
    variants = [
        vr for vr in (vobj.get("variants") or [])
        if isinstance(vr, dict) and str(vr.get("content_type", "")).lower() == "video/mp4" and str(vr.get("url", "")).startswith("http")
    ]
    if variants:
        variants.sort(key=lambda vr: int(vr.get("bitrate") or 0), reverse=True)
        return str(variants[0]["url"])
    direct = str(vobj.get("url") or "")
    return direct if direct.startswith("http") else None


def _resolve_twitter_fallback_url(url: str) -> Optional[str]:
    """Fallback resolver for X / Twitter videos via FxTwitter / VxTwitter public JSON APIs."""
    tweet_id, media_idx = _extract_tweet_id_and_index(url)
    if not tweet_id:
        return None
    ua_hdrs = {
        "User-Agent": f"RahabiDownloader-iOS/{SCRIPT_VERSION}",
        "Accept": "application/json",
    }
    try:
        with urllib.request.urlopen(urllib.request.Request(f"https://api.fxtwitter.com/i/status/{tweet_id}", headers=ua_hdrs), timeout=10) as resp:
            if 200 <= resp.status < 300:
                found = _parse_fxtwitter_video_url(resp.read().decode("utf-8", errors="replace"), media_idx)
                if found:
                    return found
    except Exception:
        pass
    try:
        with urllib.request.urlopen(urllib.request.Request(f"https://api.vxtwitter.com/i/status/{tweet_id}", headers=ua_hdrs), timeout=10) as resp:
            if 200 <= resp.status < 300:
                data = json.loads(resp.read().decode("utf-8", errors="replace"))
                vids = [m for m in (data.get("media_extended") or []) if m.get("type") in ("video", "gif") and str(m.get("url", "")).startswith("http")]
                if vids:
                    chosen_idx = max(0, min((media_idx or 1) - 1, len(vids) - 1))
                    return str(vids[chosen_idx]["url"])
    except Exception:
        pass
    return None


def _get_download_strategies(platform: str, has_cookies: bool) -> List[Tuple[str, Optional[str]]]:
    """Return ordered (strategy_name, extractor_args) fallback strategies for a platform."""
    if platform == "YouTube":
        if has_cookies:
            return [
                ("default", None),
                ("tv_embedded", "youtube:player_client=tv_embedded"),
                ("mediaconnect", "youtube:player_client=mediaconnect"),
                ("android_vr", "youtube:player_client=android_vr"),
            ]
        return list(YOUTUBE_CLIENT_STRATEGIES)
    if platform == "X / Twitter":
        return [
            ("default", None),
            ("syndication", "twitter:api=syndication"),
        ]
    return [("default", None)]


def _format_error_message(raw_err: str, platform: str) -> str:
    """Map common yt-dlp error messages to clear bilingual Arabic + English messages."""
    low = raw_err.lower()
    if platform == "X / Twitter" and any(k in low for k in ("bounced", "tweetunavailable", "suspended", "protected", "nsfw")):
        return (
            "تعذّر الوصول لهذا المنشور على X (مقيّد أو محذوف أو يتطلب تسجيل دخول عبر "
            f"{DEFAULT_COOKIES_NAME}). / X restricted or bounced this post."
        )
    if any(k in low for k in ("login required", "cookies", "rate-limit", "sign in to confirm", "private")):
        return (
            f"هذا الرابط من {platform} يتطلب تسجيل دخول أو كوكيز محلية "
            f"(ضع ملف {DEFAULT_COOKIES_NAME} في ~/Documents إن كان المقطع خاصاً). "
            f"/ {platform} requires login or cookies."
        )
    if "unsupported url" in low:
        return "الرابط غير مدعوم حالياً / Unsupported URL."
    if "unavailable" in low or "removed" in low or "not found" in low:
        return "الفيديو غير متاح أو تم حذفه / Video is unavailable or removed."
    lines = [ln.strip() for ln in raw_err.splitlines() if ln.strip()]
    tail = lines[-1] if lines else "Unknown download error"
    return f"فشل التحميل / Download failed: {tail[:220]}"


def self_update(script_path: Path, quiet: bool = False) -> Dict[str, Any]:
    """Download the latest rahabi_ios.py from GitHub and upgrade yt-dlp via pip."""
    script_updated = False
    script_note = ""
    try:
        req = urllib.request.Request(
            RAW_SCRIPT_URL,
            headers={"User-Agent": f"RahabiDownloader-iOS/{SCRIPT_VERSION}"},
        )
        with urllib.request.urlopen(req, timeout=20) as resp:
            raw_bytes = resp.read()
        content = raw_bytes.decode("utf-8")
        if "SCRIPT_VERSION" not in content or "def main(" not in content:
            return {
                "ok": False,
                "mode": "update",
                "error": "ملف التحديث غير صالح أو تالف / Downloaded script failed validation.",
                "version": SCRIPT_VERSION,
            }
        tmp_path = script_path.with_suffix(".py.tmp")
        tmp_path.write_text(content, encoding="utf-8")
        os.replace(tmp_path, script_path)
        script_updated = True
        ver_match = re.search(r'SCRIPT_VERSION\s*=\s*"([^"]+)"', content)
        new_ver = ver_match.group(1) if ver_match else SCRIPT_VERSION
        script_note = f"تم تحديث السكربت إلى v{new_ver}"
    except Exception as exc:
        return {
            "ok": False,
            "mode": "update",
            "error": f"تعذر تحديث السكربت من GitHub / Script update failed: {exc}",
            "version": SCRIPT_VERSION,
        }

    ok, yt_info = _install_or_upgrade_yt_dlp(quiet=quiet)
    if not ok:
        return {
            "ok": False,
            "mode": "update",
            "error": yt_info,
            "version": SCRIPT_VERSION,
        }

    return {
        "ok": True,
        "mode": "update",
        "message": f"{script_note} ومحرك yt-dlp ({yt_info}) بنجاح! / Updated successfully.",
        "script_updated": script_updated,
        "yt_dlp_version": yt_info,
        "version": SCRIPT_VERSION,
    }


def _find_downloaded_file(stdout_text: str, out_dir: Path, before_files: set[str]) -> Optional[Path]:
    """Locate the downloaded output file from yt-dlp --print output or directory diff."""
    for line in reversed(stdout_text.splitlines()):
        candidate_str = line.strip().strip('"')
        if not candidate_str:
            continue
        candidate = Path(candidate_str)
        if candidate.is_file():
            return candidate
    after_files = [p for p in out_dir.iterdir() if p.is_file() and p.name not in before_files]
    if after_files:
        after_files.sort(key=lambda p: p.stat().st_mtime, reverse=True)
        return after_files[0]
    return None


def build_callback_url(shortcut_name: str, payload: Dict[str, Any]) -> str:
    """Build an Apple Shortcuts callback URL passing JSON payload as text input."""
    encoded_name = urllib.parse.quote(shortcut_name)
    encoded_text = urllib.parse.quote(json.dumps(payload, ensure_ascii=False))
    return f"shortcuts://run-shortcut?name={encoded_name}&input=text&text={encoded_text}"


def build_simple_callback_url(shortcut_name: str, text_value: str) -> str:
    """Build a Shortcuts callback URL passing plain text (e.g., rahabi_out/file.mp4)."""
    encoded_name = urllib.parse.quote(shortcut_name)
    encoded_text = urllib.parse.quote(text_value, safe="")
    return f"shortcuts://run-shortcut?name={encoded_name}&input=text&text={encoded_text}"


def invoke_callback(callback_url: str) -> bool:
    """Open a Shortcuts callback URL inside a-Shell / a-Shell mini."""
    for tool in ("openurl", "open"):
        exe = shutil.which(tool)
        if exe:
            try:
                res = subprocess.run([exe, callback_url], check=False)
                if res.returncode == 0:
                    return True
            except Exception:
                continue
    try:
        return bool(webbrowser.open(callback_url))
    except Exception:
        return False


def _enrich_payload(payload: Dict[str, Any]) -> Dict[str, Any]:
    """Ensure every payload contains ASCII status and rahabi_cb marker for Shortcuts."""
    enriched = dict(payload)
    enriched["rahabi_cb"] = "1"
    if "status" not in enriched:
        if enriched.get("ok"):
            enriched["status"] = "updated" if enriched.get("mode") in ("update", "setup") else "ok"
        else:
            enriched["status"] = "error"
    return enriched


def _resolve_default_out_dir() -> Path:
    """Prefer a-Shell's shared $SHORTCUTS App Group dir so GetFileIntent finds outputs."""
    shortcuts_env = os.environ.get("SHORTCUTS", "").strip()
    if shortcuts_env:
        shortcuts_dir = Path(shortcuts_env).expanduser()
        try:
            shortcuts_dir.mkdir(parents=True, exist_ok=True)
            if shortcuts_dir.is_dir():
                return shortcuts_dir / OUT_DIR_NAME
        except OSError:
            pass
    docs_dir = Path.home() / "Documents"
    if docs_dir.is_dir():
        return docs_dir / OUT_DIR_NAME
    return Path.cwd() / OUT_DIR_NAME


def _run_download(args: argparse.Namespace, quiet: bool) -> Dict[str, Any]:
    raw_url = args.url or ""
    url = extract_url(raw_url)
    if not url and not raw_url.strip():
        clip = read_clipboard()
        if clip:
            url = extract_url(clip)
            if url:
                _log("[Rahabi] Using URL from clipboard.", quiet=quiet)
    if not url:
        return {
            "ok": False,
            "mode": args.mode,
            "error": "لم يتم العثور على رابط صالح. انسخ رابط الفيديو وجرّب مرة أخرى. / No valid URL found.",
            "version": SCRIPT_VERSION,
        }

    platform = detect_platform(url)
    ok, yt_info = ensure_yt_dlp(quiet=quiet)
    if not ok:
        return {
            "ok": False,
            "mode": args.mode,
            "error": yt_info,
            "version": SCRIPT_VERSION,
        }

    yt_cmd = _resolve_yt_dlp_cmd()
    if not yt_cmd:
        return {
            "ok": False,
            "mode": args.mode,
            "error": "تعذر تشغيل محرك yt-dlp داخل a-Shell mini. / Unable to locate yt-dlp executable.",
            "version": SCRIPT_VERSION,
        }

    cwd = Path.cwd()
    out_dir = Path(args.out_dir).expanduser() if args.out_dir else _resolve_default_out_dir()
    out_dir.mkdir(parents=True, exist_ok=True)
    cleanup_old_files(out_dir, max_keep=3)
    before_files = {p.name for p in out_dir.iterdir() if p.is_file()}

    ffmpeg_available = has_ffmpeg()
    cookies_path = resolve_cookies_path(args.cookies)
    download_url = url
    if platform == "Threads":
        _log("[Rahabi] Resolving Threads direct video URL...", quiet=quiet)
        resolved_threads_url, threads_err = _resolve_threads_direct_url(url, cookies_path)
        if not resolved_threads_url:
            return {
                "ok": False,
                "mode": args.mode,
                "platform": platform,
                "error": threads_err or _format_error_message("unsupported url", platform),
                "version": SCRIPT_VERSION,
            }
        download_url = resolved_threads_url

    out_template = "%(title).55s_%(id)s.%(ext)s"
    strategies = _get_download_strategies(platform, cookies_path is not None)

    _log(f"[Rahabi] Platform: {platform} | Mode: {args.mode} | FFmpeg: {ffmpeg_available}", quiet=quiet)

    final_file: Optional[Path] = None
    used_strategy = "default"
    last_err = ""

    for idx, (strategy_name, ext_args) in enumerate(strategies):
        yt_args = build_yt_dlp_args(
            mode=args.mode,
            url=download_url,
            out_template=out_template,
            ffmpeg_available=ffmpeg_available,
            subtitles=bool(args.subtitles),
            cookies_path=None if platform == "Threads" else cookies_path,
            extractor_args=ext_args,
            out_dir=out_dir,
        )
        _log(f"[Rahabi] Downloading via yt-dlp ({yt_info}) [{strategy_name}]...", quiet=quiet)

        try:
            res = subprocess.run(
                [*yt_cmd, *yt_args],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                timeout=600,
                check=False,
            )
        except subprocess.TimeoutExpired:
            return {
                "ok": False,
                "mode": args.mode,
                "error": "انتهت مهلة التحميل. تأكد من الاتصال وحاول مجدداً. / Download timed out.",
                "version": SCRIPT_VERSION,
            }
        except Exception as exc:
            return {
                "ok": False,
                "mode": args.mode,
                "error": f"حدث خطأ غير متوقع أثناء التحميل / Unexpected error: {exc}",
                "version": SCRIPT_VERSION,
            }

        if res.returncode == 0:
            candidate = _find_downloaded_file(res.stdout or "", out_dir, before_files)
            if candidate is not None and candidate.is_file():
                final_file = candidate
                used_strategy = strategy_name
                break
            last_err = "Output file not found after yt-dlp exited 0."
        else:
            last_err = (res.stderr or res.stdout or "").strip()

        if idx < len(strategies) - 1:
            _log(
                f"[Rahabi] Strategy '{strategy_name}' failed: {_extract_error_tail(last_err)}",
                quiet=quiet,
            )

    if (final_file is None or not final_file.is_file()) and platform == "X / Twitter":
        _log("[Rahabi] Trying X fallback resolver (fxtwitter/vxtwitter)...", quiet=quiet)
        fb_url = _resolve_twitter_fallback_url(url)
        if fb_url:
            yt_args = build_yt_dlp_args(
                mode=args.mode,
                url=fb_url,
                out_template=out_template,
                ffmpeg_available=ffmpeg_available,
                subtitles=False,
                cookies_path=None,
                extractor_args=None,
                out_dir=out_dir,
            )
            try:
                res = subprocess.run(
                    [*yt_cmd, *yt_args],
                    stdout=subprocess.PIPE,
                    stderr=subprocess.PIPE,
                    text=True,
                    timeout=600,
                    check=False,
                )
                if res.returncode == 0:
                    candidate = _find_downloaded_file(res.stdout or "", out_dir, before_files)
                    if candidate is not None and candidate.is_file():
                        final_file = candidate
                        used_strategy = "fxtwitter"
            except Exception:
                pass

    if final_file is None or not final_file.is_file():
        raw_tail = _extract_error_tail(last_err)
        _log(f"[Rahabi] Detail: {raw_tail}", quiet=quiet)
        if last_err == "Output file not found after yt-dlp exited 0.":
            return {
                "ok": False,
                "mode": args.mode,
                "platform": platform,
                "error": "اكتمل الأمر ولكن لم يتم العثور على الملف الناتج. / Output file not found.",
                "raw_error": raw_tail,
                "version": SCRIPT_VERSION,
            }
        return {
            "ok": False,
            "mode": args.mode,
            "platform": platform,
            "error": _format_error_message(last_err, platform),
            "raw_error": raw_tail,
            "version": SCRIPT_VERSION,
        }

    if args.mode in VIDEO_MODES:
        final_file = _ensure_ios_compatible_video(final_file, quiet=quiet)

    size_mb = round(final_file.stat().st_size / (1024 * 1024), 2)
    abs_file = str(final_file.resolve())
    if out_dir.resolve() == _resolve_default_out_dir().resolve():
        rel_file = f"{OUT_DIR_NAME}/{final_file.name}"
    else:
        rel_file = _relative_output_path(final_file, cwd)
    kind = "audio" if args.mode in AUDIO_MODES else "video"

    return {
        "ok": True,
        "status": "ok",
        "mode": args.mode,
        "kind": kind,
        "file": abs_file,
        "rel_file": rel_file,
        "filename": final_file.name,
        "platform": platform,
        "client": used_strategy,
        "size_mb": size_mb,
        "version": SCRIPT_VERSION,
    }


def _build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="rahabi_ios.py",
        description="Rahabi Downloader backend script for Apple Shortcuts + a-Shell mini.",
    )
    parser.add_argument(
        "--mode",
        default="video_1080",
        help="Download or maintenance mode (canonical name or Arabic/English quick-list label).",
    )
    parser.add_argument(
        "--url",
        default="",
        help="Media URL (or Share Sheet text containing a URL).",
    )
    parser.add_argument(
        "--subtitles",
        action="store_true",
        help="Download and embed Arabic & English subtitles (video modes only).",
    )
    parser.add_argument(
        "--cookies",
        default=None,
        help="Optional path to a Netscape cookies.txt file.",
    )
    parser.add_argument(
        "--out-dir",
        default=None,
        help=f"Optional output directory override (defaults to ./{OUT_DIR_NAME}).",
    )
    parser.add_argument(
        "--callback",
        default=None,
        help="Optional Apple Shortcut name to reopen with the JSON result via shortcuts:// callback.",
    )
    parser.add_argument(
        "--simple-callback",
        default=None,
        help="Optional Apple Shortcut name to reopen with only the relative file path on download success.",
    )
    parser.add_argument(
        "--json",
        action="store_true",
        help="Print a single JSON object to stdout for Apple Shortcuts parsing.",
    )
    return parser


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = _build_parser()
    args = parser.parse_args(argv)
    as_json = bool(args.json)

    try:
        args.mode = normalize_mode(args.mode)
    except ValueError as exc:
        payload = _enrich_payload({
            "ok": False,
            "mode": str(args.mode),
            "error": f"الوضع غير مدعوم / Unsupported mode: {exc}",
            "version": SCRIPT_VERSION,
        })
        if args.simple_callback:
            print(f"[Rahabi] Error: {payload['error']}", flush=True)
            return 0
        if args.callback:
            print(f"[Rahabi] Error: {payload['error']}", flush=True)
            invoke_callback(build_callback_url(args.callback, payload))
            return 0
        if as_json:
            print(json.dumps(payload, ensure_ascii=False), flush=True)
            return 0
        print(payload["error"], file=sys.stderr, flush=True)
        return 1

    if args.mode == "setup":
        ok, info = ensure_yt_dlp(quiet=False)
        if ok:
            payload: Dict[str, Any] = {
                "ok": True,
                "mode": "setup",
                "message": f"البيئة جاهزة! yt-dlp ({info}) | FFmpeg: {'متوفر' if has_ffmpeg() else 'غير متوفر'}",
                "yt_dlp_version": info,
                "ffmpeg": has_ffmpeg(),
                "version": SCRIPT_VERSION,
            }
        else:
            payload = {
                "ok": False,
                "mode": "setup",
                "error": info,
                "version": SCRIPT_VERSION,
            }
    elif args.mode == "update":
        payload = self_update(Path(__file__).resolve(), quiet=False)
    else:
        payload = _run_download(args, quiet=False)

    payload = _enrich_payload(payload)

    if args.simple_callback:
        if payload.get("ok") and "filename" in payload:
            cb_path = payload.get("rel_file") or f"{OUT_DIR_NAME}/{payload['filename']}"
            if not cb_path.startswith(f"{OUT_DIR_NAME}/"):
                cb_path = f"{OUT_DIR_NAME}/{payload['filename']}"
            print(f"[Rahabi] Done: {payload['filename']} ({payload.get('size_mb', 0)} MB)", flush=True)
            invoke_callback(build_simple_callback_url(args.simple_callback, cb_path))
            return 0
        if payload.get("ok"):
            print(f"[Rahabi] {payload.get('message', 'OK')}", flush=True)
            return 0
        print(f"[Rahabi] Error: {payload.get('error', 'Unknown error')}", flush=True)
        if payload.get("raw_error"):
            print(f"[Rahabi] Detail: {payload['raw_error']}", flush=True)
        return 0

    if args.callback:
        if payload.get("ok"):
            if "filename" in payload:
                print(f"[Rahabi] Done: {payload['filename']} ({payload.get('size_mb', 0)} MB)", flush=True)
            else:
                print(f"[Rahabi] {payload.get('message', 'OK')}", flush=True)
        else:
            print(f"[Rahabi] Error: {payload.get('error', 'Unknown error')}", flush=True)
        invoke_callback(build_callback_url(args.callback, payload))
        return 0

    if as_json:
        print(json.dumps(payload, ensure_ascii=False), flush=True)
        # Always exit 0 in --json mode so Apple Shortcuts can parse and display
        # friendly Arabic error alerts instead of aborting with a raw shell dialog.
        return 0

    if payload.get("ok"):
        if "file" in payload:
            print(payload["file"], flush=True)
        else:
            print(payload.get("message", "OK"), flush=True)
        return 0

    print(payload.get("error", "Error"), file=sys.stderr, flush=True)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
