# Vivian Android device QA — 2026-12-20

Baseline: signed public Vivian 1.1.1 (version code 3), installed after user-approved removal of differently signed 1.0.0. Physical Galaxy A52 5G; custom ROM reports SM-S901E. No device restart. Do not copy screenshots or account state into source control.

## Reproduced on official 1.1.1
* More tab: launch Chat, tap More. Android recorded three app exceptions, not ANRs, in the confirmed reproduction window. Exception: `java.util.NoSuchElementException: Collection contains no element matching the predicate`, originating in `OutlinedTextFieldMeasurePolicy`. The old More search uses M3 OutlinedTextField; fresh More uses a BasicTextField with explicit Compose layout.
* Settings workaround: Chat header menu → drawer Settings gear. Check for updates pressed six times; Settings remained responsive six times, no new Vivian crash or ANR events, no visible status in the sampled UI after each click. The original snackbar effect consumed its own key before waiting for the snackbar; QA branch separates their lifetimes and renders update status inline.
* Update test interaction sample, not a device-wide benchmark: 58 frames; 19 janky (32.76%); p95 57 ms; total PSS 105,097 KiB. Includes accessibility observation and UI transitions, so use the same scripted scope if choosing to compare.
* Black system icons over the dark app surface also reproduced. QA branch derives icon appearance from app theme for signed-in screens.

## Repeat before distributing
1. Fresh login shell renders sign-in and all secondary methods; do not use production accounts in synthetic QA.
2. Chat → More → Settings → toolbar Back → More repeatedly; type and clear Search, exercise focus and IME, rotate; check any crash/ANR after each loop. Repeat light and dark.
3. Settings update outcomes: in-flight, up-to-date, offline/403/404, available, download cancellation, signer mismatch, explicit system installer only. Emulated fixtures and actual public channel tests are distinct. Do not install over the existing A52 release without fresh user authorization.
4. Dock click + same-track horizontal drag on phone, cancellation/no accidental taps, left rail vertical drag on tablet, screen reader selects actual tab, reduced motion.
5. Chat: first send while IME open, text bubble travels from composer to real list row, no duplicated semantics or bubble, photo/caption, failure original-ID retry, switch conversation mid-flight without ghost callbacks.
6. Fresh Companion: no interactive Orb, real local avatar system, explicit camera permission launch, original full-screen CameraX feed/capture, close/back, no fallback from failed capture to unintended media attachment. On A52 do not enable camera/mic or capture audio/images while user is asleep.
7. After UI gates pass, profile launch/frame time/PSS, then improve off-main work and backend hotspots with measured regression targets. Do not describe emulator behavior as Samsung hardware results.