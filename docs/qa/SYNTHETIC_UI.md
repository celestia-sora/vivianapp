# Synthetic native UI loop

This is an offline integration check for the real mobile Compose controls, not a login bypass or a test on a user's phone. Use a disposable, **unlocked portrait phone AVD** with standard display/font scale. It refuses every physical device by default.

1. With the project's usual JDK/SDK environment, build **only** the synthetic debug package:
   `gradlew.bat :app:assembleDebug -PvivianSyntheticUi=true --offline --max-workers=1`.
   Do **not** also set `vivianPreview`.
2. With one known AVD already running, run e.g. in PowerShell:
   `.\scripts\qa\run-synthetic-ui.ps1 -Serial emulator-5554 -Apk .\app\build\outputs\apk\debug\app-debug.apk -Adb "$env:ANDROID_HOME\platform-tools\adb.exe" -Aapt "$env:ANDROID_HOME\build-tools\36.0.0\aapt.exe"`.
   Substitute the installed Build Tools version if needed. The default runner refuses a physical serial or non-AVD hardware. All modes reject an unexpected package, Internet-capable APK or launchable activity. It never enumerates devices or resets user state.
3. Each case emits a fixed START marker before touching the UI and PASS when it finishes (`VivianSyntheticQA` in Android logs and instrumentation status), so a process crash has an ordered last-started case. Critical transitions emit STEP breadcrumbs too. The fixture waits for real input focus and dismisses its own IME before tests that navigate away from an editor; the first-send test keeps the composer focused. A passing run returns `result=PASS` and `INSTRUMENTATION_CODE: -1`.
   Rebuild/re-run after a patch. A 90 s timeout stops **only** the synthetic package. No screenshot, account, payload, or broad logcat collection.

The synthetic-only manifest removes Internet/camera/mic/install permissions, MainActivity and the FileProvider. There is no launcher or deep link. Its non-exported Activity directly renders the production composables under a **different package ID** with fixed in-memory inputs and local callbacks; it never starts a view model. Opening Google in the signed-out UI deliberately fails via an intercepted Intent; no browser or account is touched. Both the instrumentation and host reject non-emulator hardware unless the fixture's owner explicitly selects the lab-phone exception. The sources/manifest are never used by release or ordinary debug builds. Android's debug signing is used only to build/install this fixture, not to sign a user release.

### Optional: authorized wired lab phone only

If the tester has permission to use the single connected Galaxy A52 5G (including the S22 SM-S901E custom ROM), supply **both** its exact USB serial and `-AllowWiredTestDevice`. The script checks the selected serial, expected model, and the stable Vivian installation's exact APK path/version before and after. It installs only `com.celestiasora.vivian.syntheticqa`, does not change phone settings, and never clears or replaces stable Vivian. The screen must be unlocked; the fixture will temporarily take the foreground. This run still uses synthetic data, not the signed-in stable app.

## What this covers

- Signed-out UI: heading, primary action, local error feedback, email-method chooser and Back.
- Dock: a touch drag canceled before release must not navigate; complete the same drag from Chat to More and it must select only once; tapping More again does not select twice.
- More: open, edit an empty Search, clear it, leave and enter again; Settings: measure, type in and clear blank personality instructions. More → Settings: clickable settings icon, Plugins, Appearance, independent App/Reply controls and a single dark-mode callback.
- Scroll to **Check for updates**, tap, tap while busy, assert the actual checking and up-to-date text from the synthetic result, tap again, and back. Timing of the simulated check is under the runner's control; the button's busy/availability semantics and scrolling are the **real** Settings implementation.

- Chat: focus the real composer, enter text, tap Send once and locate the final outgoing bubble above the cleared composer. Trigger a deterministic synthetic failure, then invoke the real Retry control and require one callback without another Send. This checks UI semantics, not the real retry backend or the visual path of every animation frame.

Not an OTA installation, ANR reproduction on the Galaxy A52, provider round-trip, frame-time benchmark, camera check or proof of full web parity. Keep those as separate device/release checks.
