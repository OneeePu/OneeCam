#!/usr/bin/env python3
"""Offline source guards: brace balance, unused imports, manifest sanity.

Runs in CI before Gradle so obvious Kotlin errors surface early without a
full Android toolchain.
"""
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
SRC = os.path.join(ROOT, "app", "src", "main", "java")
ANDROID_NS = "{http://schemas.android.com/apk/res/android}"

# Kotlin property delegates (`by remember`) expand to getValue/setValue
# operators that never appear by name, so they must not be flagged.
ALLOWLIST = {"getValue", "setValue", "provideDelegate"}

errors = []


def check_kotlin(path):
    text = open(path, encoding="utf-8").read()
    if text.count("{") != text.count("}"):
        errors.append(f"unbalanced braces in {path}")
    body = re.sub(r"^import .*$", "", text, flags=re.M)
    for m in re.finditer(r"^import ([\w.]+)\.(\w+)$", text, flags=re.M):
        name = m.group(2)
        if name in ALLOWLIST:
            continue
        if not re.search(r"\b" + re.escape(name) + r"\b", body):
            errors.append(f"unused import {m.group(0)} in {path}")


def check_manifest(path):
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        errors.append(f"manifest XML error in {path}: {exc}")
        return
    root = tree.getroot()
    if root.get("package"):
        errors.append("manifest must not declare package (use namespace)")
    app = root.find("application")
    if app is None:
        errors.append("manifest missing <application>")
        return
    if app.get(f"{ANDROID_NS}label") is None:
        errors.append("manifest application missing android:label")
    activities = app.findall("activity")
    if not activities:
        errors.append("manifest has no activity")
    if not any(a.get(f"{ANDROID_NS}exported") == "true" for a in activities):
        errors.append("no launcher activity exported")


def main():
    for dirpath, _, files in os.walk(SRC):
        for name in files:
            if name.endswith(".kt"):
                check_kotlin(os.path.join(dirpath, name))
    manifest = os.path.join(ROOT, "app", "src", "main", "AndroidManifest.xml")
    if os.path.exists(manifest):
        check_manifest(manifest)
    else:
        errors.append("AndroidManifest.xml missing")

    if errors:
        for e in errors:
            print("FAIL:", e, file=sys.stderr)
        return 1
    print("sources ok")
    return 0


if __name__ == "__main__":
    sys.exit(main())
