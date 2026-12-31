#!/usr/bin/env python3
"""Generate the unsigned binary-plist Apple Shortcut for Rahabi Downloader (iOS).

The generated .shortcut file is signed officially on macOS (e.g. GitHub Actions
`macos-latest`) via:
    shortcuts sign --mode anyone --input unsigned.shortcut --output Rahabi-Downloader.shortcut

Usage:
    python3 ios/build_shortcut.py --app mini --output Rahabi-Downloader-unsigned.shortcut
"""

from __future__ import annotations

import argparse
import plistlib
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional, Sequence, Tuple, Union

SHORTCUT_NAME = "Rahabi Downloader"
RAW_SCRIPT_URL = (
    "https://raw.githubusercontent.com/moaath-rahabi/Rahabi-YT-Downloader/main/ios/rahabi_ios.py"
)

OBJ_CHAR = "\ufffc"

AttachmentSpec = Dict[str, Any]
TokenPart = Union[str, AttachmentSpec]


def _new_uuid() -> str:
    return str(uuid.uuid4()).upper()


def _utf16_len(text: str) -> int:
    return len(text.encode("utf-16-le")) // 2


def output_ref(
    output_uuid: str,
    output_name: str,
    aggrandizements: Optional[List[Dict[str, Any]]] = None,
) -> AttachmentSpec:
    spec: AttachmentSpec = {
        "OutputName": output_name,
        "OutputUUID": output_uuid,
        "Type": "ActionOutput",
    }
    if aggrandizements:
        spec["Aggrandizements"] = aggrandizements
    return spec


def var_ref(var_name: str) -> AttachmentSpec:
    return {
        "Type": "Variable",
        "VariableName": var_name,
    }


def extension_input_ref() -> AttachmentSpec:
    return {"Type": "ExtensionInput"}


def token_attachment(val_dict: AttachmentSpec) -> Dict[str, Any]:
    return {
        "Value": val_dict,
        "WFSerializationType": "WFTextTokenAttachment",
    }


def token_string(parts: Sequence[TokenPart]) -> Dict[str, Any]:
    """Serialize a WFTextTokenString with exact UTF-16 code-unit attachment ranges."""
    buf: List[str] = []
    attachments: Dict[str, AttachmentSpec] = {}
    offset_u16 = 0
    for part in parts:
        if isinstance(part, str):
            buf.append(part)
            offset_u16 += _utf16_len(part)
        else:
            attachments[f"{{{offset_u16}, 1}}"] = part
            buf.append(OBJ_CHAR)
            offset_u16 += 1
    return {
        "Value": {
            "attachmentsByRange": attachments,
            "string": "".join(buf),
        },
        "WFSerializationType": "WFTextTokenString",
    }


def _action(identifier: str, params: Dict[str, Any]) -> Dict[str, Any]:
    return {
        "WFWorkflowActionIdentifier": identifier,
        "WFWorkflowActionParameters": params,
    }


def _get_dict_value(
    dict_uuid: str,
    dict_name: str,
    key: str,
    out_uuid: str,
    out_name: str,
) -> Dict[str, Any]:
    return _action(
        "is.workflow.actions.getvalueforkey",
        {
            "CustomOutputName": out_name,
            "UUID": out_uuid,
            "WFDictionaryKey": key,
            "WFGetDictionaryValueType": "Value",
            "WFInput": token_attachment(output_ref(dict_uuid, dict_name)),
        },
    )


def _if_has_value(group_id: str, target_ref: AttachmentSpec, coerce_string: bool = False) -> Dict[str, Any]:
    ref = dict(target_ref)
    if coerce_string:
        ref["Aggrandizements"] = [
            {
                "CoercionItemClass": "WFStringContentItem",
                "Type": "WFCoercionVariableAggrandizement",
            }
        ]
    return _action(
        "is.workflow.actions.conditional",
        {
            "GroupingIdentifier": group_id,
            "WFCondition": 100,
            "WFControlFlowMode": 0,
            "WFInput": {
                "Type": "Variable",
                "Variable": token_attachment(ref),
            },
        },
    )


def _if_equals(group_id: str, target_ref: AttachmentSpec, expected: str) -> Dict[str, Any]:
    ref = dict(target_ref)
    ref["Aggrandizements"] = [
        {
            "CoercionItemClass": "WFStringContentItem",
            "Type": "WFCoercionVariableAggrandizement",
        }
    ]
    return _action(
        "is.workflow.actions.conditional",
        {
            "GroupingIdentifier": group_id,
            "WFCondition": 4,
            "WFConditionalActionString": expected,
            "WFControlFlowMode": 0,
            "WFInput": {
                "Type": "Variable",
                "Variable": token_attachment(ref),
            },
        },
    )


def _otherwise(group_id: str) -> Dict[str, Any]:
    return _action(
        "is.workflow.actions.conditional",
        {
            "GroupingIdentifier": group_id,
            "WFControlFlowMode": 1,
        },
    )


def _end_if(group_id: str) -> Dict[str, Any]:
    return _action(
        "is.workflow.actions.conditional",
        {
            "GroupingIdentifier": group_id,
            "WFControlFlowMode": 2,
        },
    )


def build_workflow(app_variant: str = "mini") -> Dict[str, Any]:
    """Construct the full Apple Shortcuts workflow dictionary."""
    if app_variant == "mini":
        bundle = "AsheKube.app.a-Shell-mini"
    elif app_variant == "full":
        bundle = "AsheKube.app.a-Shell"
    else:
        raise ValueError(f"Unsupported app variant: {app_variant}")

    actions: List[Dict[str, Any]] = []

    # 1. Header comment
    actions.append(
        _action(
            "is.workflow.actions.comment",
            {
                "WFCommentActionText": (
                    "Rahabi Downloader for iOS — Official Open-Source Shortcut (GPL-3.0)\n"
                    "Powered by a-Shell mini + yt-dlp + FFmpeg.\n"
                    "https://github.com/moaath-rahabi/Rahabi-YT-Downloader"
                )
            },
        )
    )

    # 2. Callback detection (Pass 2 — returning from a-Shell mini via shortcuts://)
    u_cb_dict = _new_uuid()
    u_cb_flag = _new_uuid()
    u_cb_status = _new_uuid()
    u_cb_err = _new_uuid()
    u_cb_msg = _new_uuid()
    u_cb_file = _new_uuid()
    u_cb_kind = _new_uuid()
    u_got_file = _new_uuid()

    g_cb = _new_uuid()
    g_err = _new_uuid()
    g_upd = _new_uuid()
    g_kind = _new_uuid()

    actions.append(
        _action(
            "is.workflow.actions.detect.dictionary",
            {
                "CustomOutputName": "cbDict",
                "UUID": u_cb_dict,
                "WFInput": token_attachment(extension_input_ref()),
            },
        )
    )
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "rahabi_cb", u_cb_flag, "rahabiCb"))

    actions.append(_if_has_value(g_cb, output_ref(u_cb_flag, "rahabiCb"), coerce_string=True))
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "status", u_cb_status, "cbStatus"))

    # status == "error"
    actions.append(_if_equals(g_err, output_ref(u_cb_status, "cbStatus"), "error"))
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "error", u_cb_err, "cbError"))
    actions.append(
        _action(
            "is.workflow.actions.alert",
            {
                "WFAlertActionCancelButtonShown": False,
                "WFAlertActionMessage": token_string([output_ref(u_cb_err, "cbError")]),
                "WFAlertActionTitle": SHORTCUT_NAME,
            },
        )
    )
    actions.append(_action("is.workflow.actions.exit", {"WFResult": {}}))
    actions.append(_end_if(g_err))

    # status == "updated"
    actions.append(_if_equals(g_upd, output_ref(u_cb_status, "cbStatus"), "updated"))
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "message", u_cb_msg, "cbMessage"))
    actions.append(
        _action(
            "is.workflow.actions.notification",
            {
                "UUID": _new_uuid(),
                "WFNotificationActionBody": token_string([output_ref(u_cb_msg, "cbMessage")]),
                "WFNotificationActionSound": True,
                "WFNotificationActionTitle": SHORTCUT_NAME,
            },
        )
    )
    actions.append(_action("is.workflow.actions.exit", {"WFResult": {}}))
    actions.append(_end_if(g_upd))

    # Download succeeded -> fetch file from a-Shell mini
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "file", u_cb_file, "cbFile"))
    actions.append(_get_dict_value(u_cb_dict, "cbDict", "kind", u_cb_kind, "cbKind"))
    actions.append(
        _action(
            f"{bundle}.GetFileIntent",
            {
                "ShowWhenRun": False,
                "UUID": u_got_file,
                "copyFile": True,
                "errorIfNotFound": True,
                "fileName": token_string([output_ref(u_cb_file, "cbFile")]),
            },
        )
    )

    actions.append(_if_equals(g_kind, output_ref(u_cb_kind, "cbKind"), "video"))
    actions.append(
        _action(
            "is.workflow.actions.savetophotoalbum",
            {
                "UUID": _new_uuid(),
                "WFInput": token_attachment(output_ref(u_got_file, "File")),
            },
        )
    )
    actions.append(
        _action(
            "is.workflow.actions.notification",
            {
                "UUID": _new_uuid(),
                "WFNotificationActionBody": "تم حفظ الفيديو في ألبوم الصور بنجاح!",
                "WFNotificationActionSound": True,
                "WFNotificationActionTitle": SHORTCUT_NAME,
            },
        )
    )
    actions.append(_otherwise(g_kind))
    actions.append(
        _action(
            "is.workflow.actions.documentpicker.save",
            {
                "UUID": _new_uuid(),
                "WFAskWhereToSave": True,
                "WFInput": token_attachment(output_ref(u_got_file, "File")),
            },
        )
    )
    actions.append(
        _action(
            "is.workflow.actions.notification",
            {
                "UUID": _new_uuid(),
                "WFNotificationActionBody": "تم حفظ الملف الصوتي بنجاح!",
                "WFNotificationActionSound": True,
                "WFNotificationActionTitle": SHORTCUT_NAME,
            },
        )
    )
    actions.append(_end_if(g_kind))
    actions.append(_action("is.workflow.actions.exit", {"WFResult": {}}))
    actions.append(_end_if(g_cb))

    # 3. Normal launch (Pass 1 — Share Sheet or Home Screen / Clipboard)
    g_in = _new_uuid()
    u_clip = _new_uuid()
    actions.append(_if_has_value(g_in, extension_input_ref()))
    actions.append(
        _action(
            "is.workflow.actions.setvariable",
            {
                "WFInput": token_attachment(extension_input_ref()),
                "WFVariableName": "TargetURL",
            },
        )
    )
    actions.append(_otherwise(g_in))
    actions.append(_action("is.workflow.actions.getclipboard", {"UUID": u_clip}))
    actions.append(
        _action(
            "is.workflow.actions.setvariable",
            {
                "WFInput": token_attachment(output_ref(u_clip, "Clipboard")),
                "WFVariableName": "TargetURL",
            },
        )
    )
    actions.append(_end_if(g_in))

    # Menu selection
    menu_items: List[Tuple[str, str]] = [
        ("فيديو 1080p (متوافق مع الصور)", "video_1080"),
        ("فيديو 720p (سريع وخفيف)", "video_720"),
        ("أعلى جودة (حتى 4K)", "video_best"),
        ("صوت MP3", "audio_mp3"),
        ("تحديث المحرك والسكربت", "update"),
    ]
    g_menu = _new_uuid()
    actions.append(
        _action(
            "is.workflow.actions.choosefrommenu",
            {
                "GroupingIdentifier": g_menu,
                "WFControlFlowMode": 0,
                "WFMenuItems": [label for label, _ in menu_items],
                "WFMenuPrompt": f"{SHORTCUT_NAME} — اختر الجودة:",
            },
        )
    )
    for label, mode_key in menu_items:
        u_mode = _new_uuid()
        actions.append(
            _action(
                "is.workflow.actions.choosefrommenu",
                {
                    "GroupingIdentifier": g_menu,
                    "WFControlFlowMode": 1,
                    "WFMenuItemTitle": label,
                },
            )
        )
        actions.append(
            _action(
                "is.workflow.actions.gettext",
                {
                    "UUID": u_mode,
                    "WFTextActionText": mode_key,
                },
            )
        )
        actions.append(
            _action(
                "is.workflow.actions.setvariable",
                {
                    "WFInput": token_attachment(output_ref(u_mode, "Text")),
                    "WFVariableName": "Mode",
                },
            )
        )
    actions.append(
        _action(
            "is.workflow.actions.choosefrommenu",
            {
                "GroupingIdentifier": g_menu,
                "WFControlFlowMode": 2,
            },
        )
    )

    # Build a-Shell mini command text
    u_cmd = _new_uuid()
    bootstrap = (
        "clear\n"
        "cd ~/Documents\n"
        f"python3 -c \"import os,urllib.request; p='rahabi_ios.py'; "
        f"os.path.exists(p) or urllib.request.urlretrieve('{RAW_SCRIPT_URL}',p)\"\n"
        'python3 rahabi_ios.py --mode "'
    )
    cmd_parts: List[TokenPart] = [
        bootstrap,
        var_ref("Mode"),
        '" --url "',
        var_ref("TargetURL"),
        f'" --callback "{SHORTCUT_NAME}"',
    ]
    actions.append(
        _action(
            "is.workflow.actions.gettext",
            {
                "CustomOutputName": "runCmd",
                "UUID": u_cmd,
                "WFTextActionText": token_string(cmd_parts),
            },
        )
    )

    # Execute in foreground a-Shell mini window so iOS won't kill long downloads
    actions.append(
        _action(
            f"{bundle}.ExecuteCommandIntent",
            {
                "ShowWhenRun": False,
                "UUID": _new_uuid(),
                "command": token_attachment(output_ref(u_cmd, "runCmd")),
                "keepGoing": False,
                "openWindow": "open",
            },
        )
    )

    return {
        "WFQuickActionSurfaces": [],
        "WFWorkflowActions": actions,
        "WFWorkflowClientVersion": "3612.0.1.2",
        "WFWorkflowHasOutputFallback": False,
        "WFWorkflowHasShortcutInputVariables": True,
        "WFWorkflowIcon": {
            "WFWorkflowIconGlyphNumber": 61458,
            "WFWorkflowIconStartColor": 4282601983,
        },
        "WFWorkflowImportQuestions": [],
        "WFWorkflowInputContentItemClasses": [
            "WFURLContentItem",
            "WFStringContentItem",
            "WFSafariWebPageContentItem",
        ],
        "WFWorkflowMinimumClientVersion": 900,
        "WFWorkflowMinimumClientVersionString": "900",
        "WFWorkflowOutputContentItemClasses": [],
        "WFWorkflowTypes": [
            "ActionExtension",
            "NCWidget",
        ],
    }


def write_shortcut(output_path: Path, app_variant: str = "mini") -> Path:
    workflow = build_workflow(app_variant=app_variant)
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with output_path.open("wb") as fh:
        plistlib.dump(workflow, fh, fmt=plistlib.FMT_BINARY)
    return output_path


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Build unsigned Rahabi Downloader .shortcut file.")
    parser.add_argument(
        "--app",
        choices=("mini", "full"),
        default="mini",
        help="Target a-Shell edition (default: mini).",
    )
    parser.add_argument(
        "--output",
        default="Rahabi-Downloader-unsigned.shortcut",
        help="Output path for the generated binary plist .shortcut file.",
    )
    args = parser.parse_args(argv)
    out = write_shortcut(Path(args.output), app_variant=args.app)
    print(f"Generated {out} ({out.stat().st_size} bytes, app=a-Shell-{args.app})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
