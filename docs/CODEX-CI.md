# Codex Astra Max — build, test and release Desk Hub APK

You are working in the public Desk Hub Android repository. Read README.md,
review the existing code first, preserve the local-only/no-root architecture.
Use the strongest Astra model with maximum reasoning available in your session.

## Goal
Create production-quality GitHub Actions CI/CD to deliver an installable debug
APK, then harden and validate the launcher. Do not publish a release until its
candidate succeeds. Work on a feature branch and open a PR; do not merge.

## CI
- Use GitHub-hosted ubuntu-latest standard runners only; zero paid runners/services.
- Triggers: pull_request, push to main, workflow_dispatch; concurrency cancel
  superseded builds. Minimize privileges (contents: read by default).
- Pin supported actions to verified release SHAs. Install JDK 17 and SDK 35 plus
  appropriate Android build tools. Use the checked-in Gradle wrapper and verify
  distribution and wrapper integrity; cache Gradle safely.
- Run lintDebug, testDebugUnitTest and assembleDebug. Fail on real failures.
- Verify APK application ID app.vdaily.deskhub, version, manifest HOME and
  LAUNCHER entries, and debug signing with apksigner. Generate SHA256SUMS.
- Upload APK and checksum with deterministic version/commit metadata; keep
  artifacts short-lived. Upload lint and test results on failure.
- Add emulator smoke-test workflow (manual or scoped, use free Linux runner,
  timeouts). Launch the app, find apps/search, pin/unpin, persist across restart
  and verify normal launch, Home selection/restore, rotation, and unsupported
  freeform fallback. Test freeform on a compatible emulator only; don't assert
  that HONOR supports it without physical verification.
- Release workflow on version tags v* only after all checks pass. Attach APK
  and checksum to draft GitHub Release; tag and publish only on explicit owner
  approval. No Play Store upload, keys, paid resources, signing secrets or
  account changes. Debug APK is clearly labeled; document a future stable
  release signing plan without creating credentials.

## Product acceptance
- Actual Android Home launcher, not a desktop mockup. Usable tablet landscape
  and portrait, input/search, persistent favorite dock, accessible interaction,
  settings to select/restore Home. No root, internet or overlay permission
  for the core.
- Real app launch, handle removed/disabled packages and ROM refusal. Only use
  public ActivityOptions when Android supports it; report OS decides placement.
- Distinguish Home dock from system-wide taskbar. Optional Shizuku/overlay
  integration only in separately scoped follow-up, explicit opt-in.
- Write unit/instrumentation tests, test entry points, attach actual emulator
  screenshot evidence to PR, and submit CI links/APK artifact link. Report
  actual observed checks and anything not verified, especially HONOR Pad 10.
- Keep functions short, architecture simple, no hardcoded credentials or
  speculative features. Fix reversible problems yourself. Do not change
  another repo, install onto a personal device, make purchases or bypass
  Android security. Open a clean PR with checklist and test evidence.
