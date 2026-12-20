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
## Emulator loop so far
* StarlightBook emulator: supported Windows Hypervisor Platform, verified official Android 35 Google APIs image, headless AVD emulator-5584 at 1080×2340 @ 450 dpi (384×832dp equivalent). Physical A52 is separate. Do not launch user camera, mic, or auth for emulation.
* First synthetic UI pass reproduced the same Material outlined text-field crash on Android. Active native More search, history search, sign-in secondary inputs and Settings instructions no longer use the failing measure policy. This is not an update-endpoint failure.
* After switching active inputs: one loop passed gateway, real swipe/cancel navigation, More search and reentry, and More→Settings theme. Harness then failed to find the scrollable Settings list; following loop surfaced a flaky More reentry timeout rather than an Android exception. Keep fixing real instrumentation/test state; no full UI pass yet.
* Normal side-by-side preview at 003b8f0 built and launched on the emulator, 31/31 JVM tests passed. Verified new signed-out gateway, five choices visible, English→Thai changed in the app without an account. Official 1.1.1 on the A52 was not replaced by these preview builds.
* Original CameraX measure/capture primitive differs only in visibility; new Companion passes it through full-screen, with explicit permission and no interactive orb. Physical camera and real OAuth, cloud chat, calls, and plugins have not been validated. Some native subpages still lack full web parity; no release.