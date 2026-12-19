"""Unit tests for Rahabi Downloader iOS backend script (ios/rahabi_ios.py)."""

from __future__ import annotations

import io
import json
import os
import sys
import tempfile
import time
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

IOS_DIR = Path(__file__).resolve().parent.parent
if str(IOS_DIR) not in sys.path:
    sys.path.insert(0, str(IOS_DIR))

import rahabi_ios  # noqa: E402


class TestExtractUrlAndPlatform(unittest.TestCase):
    def test_extract_url_plain(self) -> None:
        self.assertEqual(
            rahabi_ios.extract_url("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        )

    def test_extract_url_arabic_share_sheet_with_trailing_punct(self) -> None:
        raw = "شوف الفيديو ده https://www.instagram.com/reel/Dgx9zyoxvpr/، ممتاز جداً!"
        self.assertEqual(
            rahabi_ios.extract_url(raw),
            "https://www.instagram.com/reel/Dgx9zyoxvpr/",
        )

    def test_extract_url_with_english_trailing_punctuation(self) -> None:
        raw = "Check this out: (https://youtu.be/abc123XYZ)."
        self.assertEqual(rahabi_ios.extract_url(raw), "https://youtu.be/abc123XYZ")

    def test_extract_url_missing(self) -> None:
        self.assertIsNone(rahabi_ios.extract_url("no link here at all"))
        self.assertIsNone(rahabi_ios.extract_url(""))
        self.assertIsNone(rahabi_ios.extract_url(None))

    def test_detect_platform(self) -> None:
        cases = {
            "https://www.youtube.com/watch?v=abc": "YouTube",
            "https://youtu.be/abc": "YouTube",
            "https://m.youtube.com/shorts/abc": "YouTube",
            "https://www.instagram.com/reel/xyz/": "Instagram",
            "https://vm.tiktok.com/ZM12345/": "TikTok",
            "https://www.facebook.com/watch/?v=123": "Facebook",
            "https://fb.watch/abc/": "Facebook",
            "https://x.com/user/status/123": "X / Twitter",
            "https://twitter.com/user/status/123": "X / Twitter",
            "https://www.reddit.com/r/videos/comments/abc/": "Reddit",
            "https://vimeo.com/123456": "Vimeo",
            "https://soundcloud.com/artist/track": "SoundCloud",
            "https://example.com/video.mp4": "Web",
        }
        for url, expected in cases.items():
            with self.subTest(url=url):
                self.assertEqual(rahabi_ios.detect_platform(url), expected)


class TestBuildYtDlpArgs(unittest.TestCase):
    def test_video_1080_with_ffmpeg(self) -> None:
        args = rahabi_ios.build_yt_dlp_args(
            mode="video_1080",
            url="https://youtu.be/abc",
            out_template="/tmp/%(title).55s_%(id)s.%(ext)s",
            ffmpeg_available=True,
        )
        self.assertIn("--restrict-filenames", args)
        self.assertIn("--no-playlist", args)
        self.assertIn("res:1080,vcodec:h264,acodec:aac,ext:mp4:m4a", args)
        self.assertIn("--merge-output-format", args)
        self.assertIn("--remux-video", args)
        self.assertIn("Merger+ffmpeg:-movflags +faststart", args)
        self.assertEqual(args[-1], "https://youtu.be/abc")

    def test_video_720_without_ffmpeg(self) -> None:
        args = rahabi_ios.build_yt_dlp_args(
            mode="video_720",
            url="https://youtu.be/xyz",
            out_template="/tmp/out.%(ext)s",
            ffmpeg_available=False,
        )
        self.assertIn("res:720,vcodec:h264,acodec:aac,ext:mp4:m4a", args)
        self.assertIn("b[height<=720][ext=mp4]/b[ext=mp4]/b", args)
        self.assertNotIn("--merge-output-format", args)

    def test_video_best_with_subtitles_and_cookies(self) -> None:
        with tempfile.NamedTemporaryFile(delete=False) as tmp:
            tmp.write(b"# Netscape HTTP Cookie File\n")
            cookie_path = Path(tmp.name)
        try:
            args = rahabi_ios.build_yt_dlp_args(
                mode="video_best",
                url="https://www.instagram.com/reel/abc/",
                out_template="/tmp/out.%(ext)s",
                ffmpeg_available=True,
                subtitles=True,
                cookies_path=cookie_path,
            )
            self.assertIn("vcodec:h264,acodec:aac,ext:mp4:m4a", args)
            self.assertIn("--write-subs", args)
            self.assertIn("--embed-subs", args)
            self.assertIn("ar,en", args)
            self.assertIn("--cookies", args)
            self.assertIn(str(cookie_path), args)
        finally:
            cookie_path.unlink(missing_ok=True)

    def test_audio_mp3_and_m4a(self) -> None:
        mp3_args = rahabi_ios.build_yt_dlp_args(
            mode="audio_mp3",
            url="https://youtu.be/audio",
            out_template="/tmp/out.%(ext)s",
            ffmpeg_available=True,
            subtitles=True,  # ignored for audio
        )
        self.assertIn("-x", mp3_args)
        self.assertIn("mp3", mp3_args)
        self.assertIn("--embed-thumbnail", mp3_args)
        self.assertNotIn("--embed-subs", mp3_args)

        m4a_args = rahabi_ios.build_yt_dlp_args(
            mode="audio_m4a",
            url="https://youtu.be/audio",
            out_template="/tmp/out.%(ext)s",
            ffmpeg_available=False,
        )
        self.assertIn("m4a", m4a_args)
        self.assertNotIn("--embed-thumbnail", m4a_args)


class TestCleanupAndMain(unittest.TestCase):
    def test_cleanup_old_files_keeps_latest_and_ignores_subdirs(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            out_dir = Path(tmpdir)
            subdir = out_dir / "keep_folder"
            subdir.mkdir()

            created: list[Path] = []
            base_time = time.time() - 100
            for idx in range(5):
                f = out_dir / f"file_{idx}.mp4"
                f.write_bytes(b"data")
                os.utime(f, (base_time + idx * 10, base_time + idx * 10))
                created.append(f)

            removed = rahabi_ios.cleanup_old_files(out_dir, max_keep=3)
            self.assertEqual(removed, 2)
            self.assertTrue(subdir.is_dir())
            self.assertFalse(created[0].exists())
            self.assertFalse(created[1].exists())
            self.assertTrue(created[2].exists())
            self.assertTrue(created[3].exists())
            self.assertTrue(created[4].exists())

    def test_main_invalid_url_json_exits_zero_with_ok_false(self) -> None:
        buf = io.StringIO()
        with redirect_stdout(buf):
            code = rahabi_ios.main(["--mode", "video_1080", "--url", "not a url", "--json"])
        self.assertEqual(code, 0)
        payload = json.loads(buf.getvalue().strip())
        self.assertFalse(payload["ok"])
        self.assertEqual(payload["mode"], "video_1080")
        self.assertIn("error", payload)

    def test_self_update_rejects_corrupted_script(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            script_path = Path(tmpdir) / "rahabi_ios.py"
            original = 'SCRIPT_VERSION = "1.0.0"\ndef main():\n    return 0\n'
            script_path.write_text(original, encoding="utf-8")

            fake_resp = mock.MagicMock()
            fake_resp.read.return_value = b"<html>404 Not Found</html>"
            fake_resp.__enter__.return_value = fake_resp
            fake_resp.__exit__.return_value = False

            with mock.patch("urllib.request.urlopen", return_value=fake_resp):
                result = rahabi_ios.self_update(script_path, quiet=True)

            self.assertFalse(result["ok"])
            self.assertEqual(script_path.read_text(encoding="utf-8"), original)

    def test_self_update_replaces_script_and_upgrades_yt_dlp(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            script_path = Path(tmpdir) / "rahabi_ios.py"
            script_path.write_text('SCRIPT_VERSION = "1.0.0"\ndef main():\n    return 0\n', encoding="utf-8")

            new_script = b'SCRIPT_VERSION = "1.1.0"\ndef main():\n    return 0\n'
            fake_resp = mock.MagicMock()
            fake_resp.read.return_value = new_script
            fake_resp.__enter__.return_value = fake_resp
            fake_resp.__exit__.return_value = False

            with (
                mock.patch("urllib.request.urlopen", return_value=fake_resp),
                mock.patch.object(rahabi_ios, "_install_or_upgrade_yt_dlp", return_value=(True, "2026.12.01")),
            ):
                result = rahabi_ios.self_update(script_path, quiet=True)

            self.assertTrue(result["ok"])
            self.assertEqual(result["yt_dlp_version"], "2026.12.01")
            self.assertIn('SCRIPT_VERSION = "1.1.0"', script_path.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
