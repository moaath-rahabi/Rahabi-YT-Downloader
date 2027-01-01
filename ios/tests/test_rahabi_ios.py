"""Unit tests for Rahabi Downloader iOS backend script (ios/rahabi_ios.py)."""

from __future__ import annotations

import io
import json
import os
import plistlib
import sys
import tempfile
import time
import unittest
import urllib.parse
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

IOS_DIR = Path(__file__).resolve().parent.parent
if str(IOS_DIR) not in sys.path:
    sys.path.insert(0, str(IOS_DIR))

import build_shortcut  # noqa: E402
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
            "https://www.threads.com/share/HiAJGjtgp": "Threads",
            "https://www.threads.net/@zuck/post/DhBo9uzkuuy": "Threads",
            "https://fxtwitter.com/user/status/123": "X / Twitter",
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

    def test_extractor_args_appended_before_url(self) -> None:
        args = rahabi_ios.build_yt_dlp_args(
            mode="video_1080",
            url="https://www.youtube.com/watch?v=4it-0TFWD20",
            out_template="/tmp/out.%(ext)s",
            ffmpeg_available=True,
            extractor_args="youtube:player_client=tv_embedded",
        )
        idx = args.index("--extractor-args")
        self.assertEqual(args[idx + 1], "youtube:player_client=tv_embedded")
        self.assertEqual(args[-1], "https://www.youtube.com/watch?v=4it-0TFWD20")

    def test_get_download_strategies(self) -> None:
        yt_no_cookies = rahabi_ios._get_download_strategies("YouTube", has_cookies=False)
        self.assertEqual(yt_no_cookies[0], ("tv_embedded", "youtube:player_client=tv_embedded"))
        self.assertEqual([name for name, _ in yt_no_cookies], ["tv_embedded", "mediaconnect", "default", "android_vr"])

        yt_with_cookies = rahabi_ios._get_download_strategies("YouTube", has_cookies=True)
        self.assertEqual(yt_with_cookies[0], ("default", None))
        self.assertEqual([name for name, _ in yt_with_cookies], ["default", "tv_embedded", "mediaconnect", "android_vr"])

        ig = rahabi_ios._get_download_strategies("Instagram", has_cookies=False)
        self.assertEqual(ig, [("default", None)])

        x_strats = rahabi_ios._get_download_strategies("X / Twitter", has_cookies=False)
        self.assertEqual(x_strats, [("default", None), ("syndication", "twitter:api=syndication")])

    def test_no_trim_filenames_and_uses_paths_flag_for_long_ios_dir(self) -> None:
        ios_dir = Path("/private/var/mobile/Containers/Data/Application/55A4EB38-B38B-49B8-A771-51101EF2FFFF/Documents/rahabi_out")
        args = rahabi_ios.build_yt_dlp_args(
            mode="video_1080",
            url="https://www.youtube.com/watch?v=4it-0TFWD20",
            out_template="%(title).55s_%(id)s.%(ext)s",
            ffmpeg_available=True,
            out_dir=ios_dir,
        )
        self.assertNotIn("--trim-filenames", args)
        p_idx = args.index("-P")
        self.assertEqual(args[p_idx + 1], str(ios_dir))
        o_idx = args.index("-o")
        self.assertEqual(args[o_idx + 1], "%(title).55s_%(id)s.%(ext)s")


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
        self.assertEqual(payload["status"], "error")
        self.assertEqual(payload["rahabi_cb"], "1")
        self.assertEqual(payload["mode"], "video_1080")
        self.assertIn("error", payload)

    def test_build_callback_url_encodes_payload(self) -> None:
        payload = {"ok": True, "status": "ok", "rahabi_cb": "1", "kind": "video", "file": "/a/b/c.mp4"}
        url = rahabi_ios.build_callback_url("Rahabi Downloader", payload)
        self.assertTrue(url.startswith("shortcuts://run-shortcut?name=Rahabi%20Downloader&input=text&text="))
        parsed = urllib.parse.urlparse(url)
        qs = urllib.parse.parse_qs(parsed.query)
        self.assertEqual(qs["name"], ["Rahabi Downloader"])
        self.assertEqual(qs["input"], ["text"])
        self.assertEqual(json.loads(qs["text"][0]), payload)

    def test_main_callback_mode_invokes_shortcuts_url(self) -> None:
        captured: list[str] = []

        def fake_invoke(cb_url: str) -> bool:
            captured.append(cb_url)
            return True

        buf = io.StringIO()
        with (
            mock.patch.object(rahabi_ios, "invoke_callback", side_effect=fake_invoke),
            redirect_stdout(buf),
        ):
            code = rahabi_ios.main(
                ["--mode", "video_1080", "--url", "invalid", "--callback", "Rahabi Downloader"]
            )
        self.assertEqual(code, 0)
        self.assertEqual(len(captured), 1)
        qs = urllib.parse.parse_qs(urllib.parse.urlparse(captured[0]).query)
        cb_payload = json.loads(qs["text"][0])
        self.assertEqual(cb_payload["rahabi_cb"], "1")
        self.assertEqual(cb_payload["status"], "error")
        self.assertFalse(cb_payload["ok"])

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

    def test_run_download_retries_youtube_fallback_to_mediaconnect(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            out_dir = Path(tmpdir)
            out_file = out_dir / "sample_4it-0TFWD20.mp4"
            calls: list[list[str]] = []

            def fake_run(cmd: list[str], **_kwargs: object) -> mock.MagicMock:
                calls.append(cmd)
                res = mock.MagicMock()
                if "youtube:player_client=tv_embedded" in cmd:
                    res.returncode = 1
                    res.stdout = ""
                    res.stderr = "ERROR: [youtube] 4it-0TFWD20: Sign in to confirm you're not a bot"
                else:
                    out_file.write_bytes(b"mp4bytes")
                    res.returncode = 0
                    res.stdout = str(out_file) + "\n"
                    res.stderr = ""
                return res

            args = rahabi_ios._build_parser().parse_args(
                ["--mode", "video_1080", "--url", "https://www.youtube.com/watch?v=4it-0TFWD20", "--out-dir", str(out_dir)]
            )
            with (
                mock.patch.object(rahabi_ios, "ensure_yt_dlp", return_value=(True, "2026.12.12")),
                mock.patch.object(rahabi_ios, "_resolve_yt_dlp_cmd", return_value=["yt-dlp"]),
                mock.patch.object(rahabi_ios, "has_ffmpeg", return_value=True),
                mock.patch.object(rahabi_ios, "resolve_cookies_path", return_value=None),
                mock.patch.object(rahabi_ios, "_ensure_ios_compatible_video", side_effect=lambda p, quiet=False: p),
                mock.patch("subprocess.run", side_effect=fake_run),
            ):
                payload = rahabi_ios._run_download(args, quiet=True)

            self.assertTrue(payload["ok"])
            self.assertEqual(payload["client"], "mediaconnect")
            self.assertEqual(payload["version"], "1.3.2")
            self.assertEqual(len(calls), 2)

    def test_run_download_all_strategies_fail_includes_raw_error(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            out_dir = Path(tmpdir)
            res = mock.MagicMock()
            res.returncode = 1
            res.stdout = ""
            res.stderr = "WARNING: something\nERROR: [youtube] 4it-0TFWD20: Sign in to confirm you're not a bot\n"

            args = rahabi_ios._build_parser().parse_args(
                ["--mode", "video_1080", "--url", "https://www.youtube.com/watch?v=4it-0TFWD20", "--out-dir", str(out_dir)]
            )
            with (
                mock.patch.object(rahabi_ios, "ensure_yt_dlp", return_value=(True, "2026.12.12")),
                mock.patch.object(rahabi_ios, "_resolve_yt_dlp_cmd", return_value=["yt-dlp"]),
                mock.patch.object(rahabi_ios, "has_ffmpeg", return_value=True),
                mock.patch.object(rahabi_ios, "resolve_cookies_path", return_value=None),
                mock.patch("subprocess.run", return_value=res) as run_mock,
            ):
                payload = rahabi_ios._run_download(args, quiet=True)

            self.assertFalse(payload["ok"])
            self.assertEqual(run_mock.call_count, 4)
            self.assertIn("YouTube", payload["error"])
            self.assertIn("Sign in to confirm", payload["raw_error"])

    def test_ensure_ios_ejs_helpers_noop_off_darwin_and_non_fatal_on_darwin(self) -> None:
        with (
            mock.patch.object(rahabi_ios, "_is_apple_darwin", return_value=False),
            mock.patch("subprocess.run") as run_mock,
        ):
            rahabi_ios._ensure_ios_ejs_helpers(force_upgrade=True, quiet=True)
            run_mock.assert_not_called()

        fail_res = mock.MagicMock()
        fail_res.returncode = 1
        fail_res.stdout = ""
        fail_res.stderr = "ERROR: offline"
        with (
            mock.patch.object(rahabi_ios, "_is_apple_darwin", return_value=True),
            mock.patch("subprocess.run", return_value=fail_res) as run_mock,
        ):
            rahabi_ios._ensure_ios_ejs_helpers(force_upgrade=True, quiet=True)
            run_mock.assert_called_once()

    def test_normalize_mode_aliases_and_invalid(self) -> None:
        cases = {
            "فيديو 1080p": "video_1080",
            "فيديو 720p": "video_720",
            "صوت MP3": "audio_mp3",
            "أعلى جودة 4K": "video_best",
            "تحديث": "update",
            "إعداد": "setup",
            "audio_m4a": "audio_m4a",
            "best": "video_best",
            "video": "video_1080",
            "": "video_1080",
            None: "video_1080",
        }
        for raw, expected in cases.items():
            with self.subTest(raw=raw):
                self.assertEqual(rahabi_ios.normalize_mode(raw), expected)
        with self.assertRaises(ValueError):
            rahabi_ios.normalize_mode("unknown_xyz")

    def test_build_simple_callback_url_encodes_slash(self) -> None:
        url = rahabi_ios.build_simple_callback_url("Rahabi Downloader", "rahabi_out/clip.mp4")
        self.assertEqual(
            url,
            "shortcuts://run-shortcut?name=Rahabi%20Downloader&input=text&text=rahabi_out%2Fclip.mp4",
        )

    def test_main_simple_callback_uses_clipboard_when_url_empty(self) -> None:
        captured: list[str] = []
        buf = io.StringIO()
        with (
            mock.patch.object(rahabi_ios, "read_clipboard", return_value="https://youtu.be/abc123") as clip_mock,
            mock.patch.object(rahabi_ios, "_run_download", wraps=rahabi_ios._run_download) as run_dl_mock,
            mock.patch.object(rahabi_ios, "ensure_yt_dlp", return_value=(True, "2026.12.12")),
            mock.patch.object(rahabi_ios, "_resolve_yt_dlp_cmd", return_value=["yt-dlp"]),
            mock.patch.object(rahabi_ios, "has_ffmpeg", return_value=True),
            mock.patch.object(rahabi_ios, "resolve_cookies_path", return_value=None),
            mock.patch.object(rahabi_ios, "_ensure_ios_compatible_video", side_effect=lambda p, quiet=False: p),
            mock.patch.object(rahabi_ios, "invoke_callback", side_effect=lambda u: captured.append(u) or True),
            tempfile.TemporaryDirectory() as tmpdir,
        ):
            out_file = Path(tmpdir) / "clip.mp4"
            out_file.write_bytes(b"data")
            fake_run_res = mock.MagicMock(returncode=0, stdout=str(out_file) + "\n", stderr="")
            with (
                mock.patch("subprocess.run", return_value=fake_run_res),
                redirect_stdout(buf),
            ):
                code = rahabi_ios.main(
                    ["--mode", "فيديو 1080p", "--url", "", "--out-dir", tmpdir, "--simple-callback", "Rahabi Downloader"]
                )
        self.assertEqual(code, 0)
        clip_mock.assert_called_once()
        run_dl_mock.assert_called_once()
        self.assertEqual(
            captured,
            ["shortcuts://run-shortcut?name=Rahabi%20Downloader&input=text&text=rahabi_out%2Fclip.mp4"],
        )

    def test_main_simple_callback_update_skips_callback(self) -> None:
        buf = io.StringIO()
        with (
            mock.patch.object(
                rahabi_ios,
                "self_update",
                return_value={"ok": True, "mode": "update", "message": "Updated OK", "version": "1.3.0"},
            ) as upd_mock,
            mock.patch.object(rahabi_ios, "invoke_callback") as cb_mock,
            redirect_stdout(buf),
        ):
            code = rahabi_ios.main(["--mode", "تحديث", "--simple-callback", "Rahabi Downloader"])
        self.assertEqual(code, 0)
        upd_mock.assert_called_once()
        cb_mock.assert_not_called()
        self.assertIn("Updated OK", buf.getvalue())

    def test_main_simple_callback_invalid_url_skips_clipboard_and_callback(self) -> None:
        buf = io.StringIO()
        with (
            mock.patch.object(rahabi_ios, "read_clipboard") as clip_mock,
            mock.patch.object(rahabi_ios, "invoke_callback") as cb_mock,
            redirect_stdout(buf),
        ):
            code = rahabi_ios.main(
                ["--mode", "فيديو 1080p", "--url", "invalid", "--simple-callback", "Rahabi Downloader"]
            )
        self.assertEqual(code, 0)
        clip_mock.assert_not_called()
        cb_mock.assert_not_called()
        self.assertIn("[Rahabi] Error:", buf.getvalue())

    def test_invoke_callback_fallback_order(self) -> None:
        cb_url = "shortcuts://run-shortcut?name=Test"
        # 1) openurl preferred
        with (
            mock.patch("shutil.which", side_effect=lambda name: "/bin/openurl" if name == "openurl" else None),
            mock.patch("subprocess.run", return_value=mock.MagicMock(returncode=0)) as run_mock,
            mock.patch("webbrowser.open") as wb_mock,
        ):
            self.assertTrue(rahabi_ios.invoke_callback(cb_url))
            run_mock.assert_called_once_with(["/bin/openurl", cb_url], check=False)
            wb_mock.assert_not_called()

        # 2) open used when openurl absent
        with (
            mock.patch("shutil.which", side_effect=lambda name: "/bin/open" if name == "open" else None),
            mock.patch("subprocess.run", return_value=mock.MagicMock(returncode=0)) as run_mock,
            mock.patch("webbrowser.open") as wb_mock,
        ):
            self.assertTrue(rahabi_ios.invoke_callback(cb_url))
            run_mock.assert_called_once_with(["/bin/open", cb_url], check=False)
            wb_mock.assert_not_called()

        # 3) webbrowser.open used when neither CLI exists
        with (
            mock.patch("shutil.which", return_value=None),
            mock.patch("subprocess.run") as run_mock,
            mock.patch("webbrowser.open", return_value=True) as wb_mock,
        ):
            self.assertTrue(rahabi_ios.invoke_callback(cb_url))
            run_mock.assert_not_called()
            wb_mock.assert_called_once_with(cb_url)


class TestBuildShortcut(unittest.TestCase):
    def _validate_token_strings(self, obj: object) -> int:
        checked = 0
        if isinstance(obj, dict):
            if obj.get("WFSerializationType") == "WFTextTokenString":
                val = obj["Value"]
                text = val["string"]
                utf16 = text.encode("utf-16-le")
                for rng, _spec in val.get("attachmentsByRange", {}).items():
                    self.assertTrue(rng.startswith("{") and rng.endswith("}"), f"Bad range: {rng}")
                    start_str, len_str = rng[1:-1].split(",")
                    start = int(start_str.strip())
                    length = int(len_str.strip())
                    self.assertEqual(length, 1)
                    code_unit = int.from_bytes(utf16[start * 2 : (start + 1) * 2], "little")
                    self.assertEqual(code_unit, 0xFFFC, f"Offset {start} does not point to U+FFFC in {text!r}")
                    checked += 1
            for v in obj.values():
                checked += self._validate_token_strings(v)
        elif isinstance(obj, list):
            for item in obj:
                checked += self._validate_token_strings(item)
        return checked

    def test_write_shortcut_produces_valid_binary_plist(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            out_path = Path(tmpdir) / "Rahabi-Downloader-unsigned.shortcut"
            build_shortcut.write_shortcut(out_path, app_variant="mini")
            raw = out_path.read_bytes()
            self.assertTrue(raw.startswith(b"bplist00"), "Expected binary plist header bplist00")
            wf = plistlib.loads(raw)

        self.assertEqual(wf["WFWorkflowMinimumClientVersion"], 900)
        self.assertTrue(wf["WFWorkflowHasShortcutInputVariables"])
        self.assertIn("ActionExtension", wf["WFWorkflowTypes"])

        actions = wf["WFWorkflowActions"]
        # Validate balanced GroupingIdentifier blocks (mode 0 start matches mode 2 end)
        groups: dict[str, list[int]] = {}
        exec_actions = []
        get_file_actions = []
        for a in actions:
            ident = a["WFWorkflowActionIdentifier"]
            params = a["WFWorkflowActionParameters"]
            if "GroupingIdentifier" in params:
                groups.setdefault(params["GroupingIdentifier"], []).append(params["WFControlFlowMode"])
            if ident == "AsheKube.app.a-Shell-mini.ExecuteCommandIntent":
                exec_actions.append(params)
            if ident == "AsheKube.app.a-Shell-mini.GetFileIntent":
                get_file_actions.append(params)

        self.assertGreaterEqual(len(groups), 5)
        for gid, modes in groups.items():
            self.assertEqual(modes[0], 0, f"Group {gid} must start with mode 0")
            self.assertEqual(modes[-1], 2, f"Group {gid} must end with mode 2")
            self.assertEqual(modes.count(0), 1, f"Group {gid} must have exactly one start")
            self.assertEqual(modes.count(2), 1, f"Group {gid} must have exactly one end")

        # Validate verified a-Shell mini intents
        self.assertEqual(len(exec_actions), 1)
        self.assertEqual(exec_actions[0]["openWindow"], "open")
        self.assertEqual(len(get_file_actions), 1)
        self.assertTrue(get_file_actions[0].get("copyFile"))
        self.assertTrue(get_file_actions[0]["errorIfNotFound"])

        # Validate UTF-16 token string offsets
        attachments_checked = self._validate_token_strings(wf)
        self.assertGreaterEqual(attachments_checked, 5)


class TestDefaultOutDir(unittest.TestCase):
    def test_prefers_shortcuts_env_dir_when_set(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            shortcuts_dir = Path(tmp) / "shared_shortcuts"
            with mock.patch.dict(os.environ, {"SHORTCUTS": str(shortcuts_dir)}, clear=False):
                resolved = rahabi_ios._resolve_default_out_dir()
                self.assertEqual(resolved, shortcuts_dir / rahabi_ios.OUT_DIR_NAME)
                self.assertTrue(shortcuts_dir.is_dir())

    def test_falls_back_when_shortcuts_env_unset(self) -> None:
        with tempfile.TemporaryDirectory() as fake_home:
            docs_dir = Path(fake_home) / "Documents"
            docs_dir.mkdir()
            env = {k: v for k, v in os.environ.items() if k != "SHORTCUTS"}
            with mock.patch.dict(os.environ, env, clear=True), mock.patch.object(
                Path, "home", return_value=Path(fake_home)
            ):
                resolved = rahabi_ios._resolve_default_out_dir()
                self.assertEqual(resolved, docs_dir / rahabi_ios.OUT_DIR_NAME)


class TestThreadsAndTwitterFallbacks(unittest.TestCase):
    def test_parse_threads_video_from_html(self) -> None:
        html = (
            '<script type="application/json">'
            '{"post":{"code":"DhBo9uzkuuy","video_versions":['
            '{"width":640,"height":480,"url":"https://cdn.example.com/480.mp4"},'
            '{"width":960,"height":720,"url":"https://cdn.example.com/720.mp4"}]}}'
            '</script>'
        )
        self.assertEqual(
            rahabi_ios._parse_threads_video_from_html(html, "DhBo9uzkuuy"),
            "https://cdn.example.com/720.mp4",
        )

    def test_parse_fxtwitter_video_url_picks_highest_bitrate(self) -> None:
        fx = json.dumps({
            "code": 200,
            "tweet": {
                "media": {
                    "videos": [{
                        "url": "https://video.twimg.com/fallback.mp4",
                        "variants": [
                            {"content_type": "application/x-mpegURL", "bitrate": 0, "url": "https://video.twimg.com/a.m3u8"},
                            {"content_type": "video/mp4", "bitrate": 500000, "url": "https://video.twimg.com/lo.mp4"},
                            {"content_type": "video/mp4", "bitrate": 2100000, "url": "https://video.twimg.com/hi.mp4"},
                        ],
                    }]
                }
            },
        })
        self.assertEqual(rahabi_ios._parse_fxtwitter_video_url(fx, 1), "https://video.twimg.com/hi.mp4")

    def test_format_error_message_for_x_bounced(self) -> None:
        msg = rahabi_ios._format_error_message("ERROR: [twitter] 123: Bounced", "X / Twitter")
        self.assertIn("X", msg)
        self.assertIn("bounced", msg.lower())

    def test_extract_tweet_id_and_index(self) -> None:
        self.assertEqual(
            rahabi_ios._extract_tweet_id_and_index("https://x.com/NajatAlMeev4kr/status/2137300138364383406/video/1"),
            ("2137300138364383406", 1),
        )


if __name__ == "__main__":
    unittest.main()
