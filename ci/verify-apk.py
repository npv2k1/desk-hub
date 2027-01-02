#!/usr/bin/env python3
"""Inspect the packaged manifest and certificate, then stage exactly the verified APK."""
import argparse
import hashlib
import os
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path


APP_ID = "app.vdaily.deskhub"
ANDROID = "{http://schemas.android.com/apk/res/android}"
DEBUG_APK = Path("app/build/outputs/apk/debug/app-debug.apk")
RELEASE_APK = Path("app/build/outputs/apk/release/app-release.apk")
RELEASE_UNSIGNED_APK = Path("app/build/outputs/apk/release/app-release-unsigned.apk")
DEBUG_DN_PATTERN = r"(?:^|, )CN=Android Debug(?:,|$)"
ALLOWED_PERMISSIONS = {
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.REQUEST_DELETE_PACKAGES",
    "android.permission.EXPAND_STATUS_BAR",
    "android.permission.SET_WALLPAPER",
    "android.permission.SET_WALLPAPER_HINTS",
    "android.permission.VIBRATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.PACKAGE_USAGE_STATS",
    f"{APP_ID}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}


def check(ok, message):
    if not ok:
        raise SystemExit(message)


def parse_args():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--variant", choices=("debug", "release"), default="debug",
                        help="Build variant to verify (default: debug)")
    parser.add_argument("--apk", type=Path, default=None,
                        help="Optional path to the APK file")
    parser.add_argument("--allow-unsigned", action="store_true",
                        help="Allow an unsigned release APK (valid only with --variant release)")
    parser.add_argument("--dist-dir", type=Path, default=Path("build/dist"),
                        help="Directory to stage the verified APK and SHA256SUMS (default: build/dist)")
    args = parser.parse_args()
    if args.allow_unsigned and args.variant != "release":
        parser.error("--allow-unsigned is only valid with --variant release")
    return args


def resolve_apk(args):
    if args.apk is not None:
        return args.apk
    if args.variant == "debug":
        return DEBUG_APK
    if RELEASE_APK.exists():
        return RELEASE_APK
    if args.allow_unsigned and RELEASE_UNSIGNED_APK.exists():
        return RELEASE_UNSIGNED_APK
    return RELEASE_APK


def verify_manifest(xml, version, code, variant):
    root = ET.fromstring(xml)
    check(root.get("package") == APP_ID, "Wrong package")
    check(root.get(ANDROID + "versionName") == version, "Wrong version name")
    check(root.get(ANDROID + "versionCode") == code, "Wrong version code")
    debuggable = root.find("application").get(ANDROID + "debuggable")
    if variant == "debug":
        check(debuggable == "true", "Expected debug build")
    else:
        check(debuggable != "true", "Release APK must not be debuggable")
    declared = {p.get(ANDROID + "name") for p in root.findall("uses-permission")}
    unexpected = sorted(p for p in declared if p not in ALLOWED_PERMISSIONS)
    check(not unexpected, f"Unexpected permissions in manifest: {unexpected}")
    check("android.permission.INTERNET" not in declared, "INTERNET permission is not allowed")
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


def verify_signer(apk, variant, allow_unsigned):
    if variant == "release" and allow_unsigned and apk.name.endswith("-unsigned.apk"):
        print("Skipping apksigner verification: unsigned release build requested.")
        return False, ""
    signer = Path(os.environ["ANDROID_HOME"]) / "build-tools/35.0.0/apksigner"
    if variant == "release" and allow_unsigned:
        proc = subprocess.run([signer, "verify", "--verbose", "--print-certs", apk],
                              text=True, capture_output=True)
        if proc.returncode != 0:
            print("Skipping apksigner verification: unsigned release build requested.")
            return False, ""
        report = proc.stdout
    else:
        report = subprocess.check_output([signer, "verify", "--verbose", "--print-certs", apk], text=True)
    print(report)
    names = re.findall(r"^Signer #\d+ certificate DN: (.*)$", report, re.MULTILINE)
    if variant == "debug":
        check(len(names) == 1 and re.search(DEBUG_DN_PATTERN, names[0]),
              "Expected one Android debug signer")
        return True, ""
    check(len(names) >= 1, "Expected at least one release signer")
    check(not any(re.search(DEBUG_DN_PATTERN, dn) for dn in names),
          "Release APK must not be signed with the Android Debug certificate")
    digest_match = re.search(r"^Signer #1 certificate SHA-256 digest:\s*([0-9a-fA-F]+)$", report, re.MULTILINE)
    check(digest_match is not None, "Could not extract Signer #1 certificate SHA-256 digest")
    return True, digest_match[1].lower()


def main():
    args = parse_args()
    apk = resolve_apk(args)
    check(apk.is_file(), f"APK not found: {apk}")

    config = Path("app/build.gradle.kts").read_text()
    version = re.search(r'versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"', config)[1]
    code = re.search(r'versionCode\s*=\s*([0-9]+)', config)[1]
    if os.getenv("GITHUB_REF_TYPE") == "tag":
        check(os.environ["GITHUB_REF_NAME"] == "v" + version, "Tag and APK version differ")

    verify_manifest(subprocess.check_output(["apkanalyzer", "manifest", "print", apk]), version, code, args.variant)
    signed, cert_sha256 = verify_signer(apk, args.variant, args.allow_unsigned)

    commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    if args.variant == "debug":
        name = f"desk-hub-{version}-debug-{commit[:12]}"
    elif signed:
        name = f"desk-hub-{version}-release-{commit[:12]}"
    else:
        name = f"desk-hub-{version}-release-unsigned-{commit[:12]}"

    dist = args.dist_dir
    dist.mkdir(parents=True, exist_ok=True)
    for stale in dist.glob("*.apk"):
        stale.unlink()
    sums_file = dist / "SHA256SUMS"
    if sums_file.exists():
        sums_file.unlink()

    target = dist / (name + ".apk")
    shutil.copyfile(apk, target)
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    sums_file.write_text(f"{digest}  {target.name}\n")
    subprocess.run(["sha256sum", "-c", "SHA256SUMS"], cwd=dist, check=True)

    status = "signed" if signed else "unsigned"
    print(f"{APP_ID} {version} ({code}) · {args.variant} ({status}) · HOME + LAUNCHER · {commit}\nSHA-256 {digest}")
    if cert_sha256:
        print(f"Cert SHA-256 {cert_sha256}")

    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a") as output:
            print(f"artifact={name}", file=output)
            print(f"apk_name={target.name}", file=output)
            print(f"version={version}", file=output)
            print(f"sha256={digest}", file=output)
            print(f"signed={'true' if signed else 'false'}", file=output)
            print(f"cert_sha256={cert_sha256}", file=output)


if __name__ == "__main__":
    main()
