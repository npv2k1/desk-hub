#!/usr/bin/env python3
"""Inspect the packaged manifest and certificate, then stage exactly the verified APK."""
import hashlib
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path


APP_ID = "app.vdaily.deskhub"
ANDROID = "{http://schemas.android.com/apk/res/android}"
APK = Path("app/build/outputs/apk/debug/app-debug.apk")
DIST = Path("build/dist")


def check(ok, message):
    if not ok:
        raise SystemExit(message)


def verify_manifest(xml, version, code):
    root = ET.fromstring(xml)
    check(root.get("package") == APP_ID, "Wrong package")
    check(root.get(ANDROID + "versionName") == version, "Wrong version name")
    check(root.get(ANDROID + "versionCode") == code, "Wrong version code")
    check(root.find("application").get(ANDROID + "debuggable") == "true", "Expected debug build")
    check(not root.findall("uses-permission"), "Review changes to the permission-free launcher")
    main = next((a for a in root.findall("application/activity")
                 if a.get(ANDROID + "name") == APP_ID + ".MainActivity"), None)
    check(main is not None and main.get(ANDROID + "exported") == "true", "Missing exported MainActivity")
    filters = []
    for intent in main.findall("intent-filter"):
        if any(a.get(ANDROID + "name") == "android.intent.action.MAIN" for a in intent.findall("action")):
            filters.append({c.get(ANDROID + "name") for c in intent.findall("category")})
    for categories in ({"HOME", "DEFAULT"}, {"LAUNCHER"}):
        required = {"android.intent.category." + name for name in categories}
        check(any(required <= actual for actual in filters), f"Missing MAIN filter for {categories}")


def verify_signer():
    signer = Path(os.environ["ANDROID_HOME"]) / "build-tools/35.0.0/apksigner"
    report = subprocess.check_output([signer, "verify", "--verbose", "--print-certs", APK], text=True)
    print(report)
    names = re.findall(r"^Signer #\d+ certificate DN: (.*)$", report, re.MULTILINE)
    check(len(names) == 1 and re.search(r"(?:^|, )CN=Android Debug(?:,|$)", names[0]),
          "Expected one Android debug signer")


def main():
    config = Path("app/build.gradle.kts").read_text()
    version = re.search(r'versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"', config)[1]
    code = re.search(r'versionCode\s*=\s*([0-9]+)', config)[1]
    if os.getenv("GITHUB_REF_TYPE") == "tag":
        check(os.environ["GITHUB_REF_NAME"] == "v" + version, "Tag and APK version differ")
    verify_manifest(subprocess.check_output(["apkanalyzer", "manifest", "print", APK]), version, code)
    verify_signer()
    commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    name = f"desk-hub-{version}-debug-{commit[:12]}"
    DIST.mkdir(parents=True, exist_ok=True)
    target = DIST / (name + ".apk")
    shutil.copyfile(APK, target)
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    (DIST / "SHA256SUMS").write_text(f"{digest}  {target.name}\n")
    subprocess.run(["sha256sum", "-c", "SHA256SUMS"], cwd=DIST, check=True)
    print(f"{APP_ID} {version} ({code}) · HOME + LAUNCHER · {commit}\nSHA-256 {digest}")
    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a") as output:
            print(f"artifact={name}", file=output)


if __name__ == "__main__":
    main()
